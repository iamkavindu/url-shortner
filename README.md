# URL Shortener

A URL shortening application built with Vaadin Flow and Spring Boot, featuring passwordless
magic link authentication, short-lived in-process caching, and type-safe SQL via jOOQ.

## Features

- **URL shortening** — create short links with Base62-encoded IDs; set optional expiry dates
- **Click analytics** — per-link click event tracking
- **Magic link authentication** — passwordless login via single-use, time-limited email links
- **In-process caching** — Caffeine-backed redirect cache for fast `GET /{code}` lookups
- **Vaadin Flow UI** — server-side Java UI for creating and managing links

## Tech Stack

| Concern           | Choice                                                           |
|-------------------|------------------------------------------------------------------|
| Language          | Java 25 (LTS)                                                    |
| UI                | Vaadin Flow 25.1.0                                               |
| Backend           | Spring Boot 4.0.4 (Spring Framework 7)                           |
| Data access       | jOOQ 3.21                                                        |
| Schema migrations | Flyway                                                           |
| Database          | PostgreSQL (production), Testcontainers PostgreSQL (dev/test)    |
| Cache             | Caffeine                                                         |
| Authentication    | Spring Security 7 — magic link (passwordless)                    |
| Build             | Maven                                                            |

## Architecture

This project follows [Tomato Architecture](https://tomato-architecture.github.io/) — a pragmatic,
framework-embracing approach with strict feature-based modularity and no unnecessary abstraction layers.

A high-level architecture diagram is published at **[https://iamkavindu.github.io/url-shortner/](https://iamkavindu.github.io/url-shortner/)**.

Key principles applied:

- **Package by feature** — related code lives together, not separated into technical layers
- **Thin delivery layer** — Vaadin views and the redirect controller only extract inputs and delegate to services
- **Application Core independence** — service classes never access `HttpServletRequest`, `SecurityContextHolder`, or any delivery-specific API; callers pass the authenticated user as a method argument
- **No unnecessary interfaces** — repositories and services are concrete classes; interfaces are added when there is a real reason
- **Embrace the framework** — `@Cacheable`, `@Transactional`, and `VaadinSecurityConfigurer` are used directly

## Project Structure

```
src/main/java/dev/iamkavindu/urlshortner/
│
├── Application.java
│
├── redirect/                    # Delivery — hot path, kept lean
│   └── RedirectController.java  # GET /{code} → 302 redirect
│
├── shorturl/                    # Feature — core URL management
│   ├── ShortUrl.java            # Domain record (isExpired, getDisplayUrl)
│   ├── ShortUrlRepository.java  # jOOQ queries
│   ├── ShortUrlService.java     # create, delete, expire
│   └── Base62.java              # Base62 encoding of DB ID
│
├── analytics/                   # Feature — click tracking
│   ├── ClickEvent.java
│   ├── ClickRepository.java
│   └── ClickService.java
│
├── auth/                        # Authentication
│   ├── SecurityConfig.java      # VaadinSecurityConfigurer
│   ├── AuthenticatedUser.java   # Vaadin helper — resolves current user in views
│   ├── MagicLinkService.java    # Token generation and email dispatch
│   ├── MagicLinkFilter.java     # Verifies token from request param
│   ├── MagicLinkTokenRepository.java
│   ├── User.java
│   └── UserRepository.java
│
├── ui/                          # Delivery — Vaadin Flow views
│   ├── MainLayout.java          # AppLayout shell with navigation
│   ├── HomeView.java            # Shorten a URL
│   ├── MyLinksView.java         # Manage owned links
│   ├── AnalyticsView.java       # Per-link click analytics
│   └── LoginView.java           # Magic link request form
│
└── infrastructure/              # Technical configuration
    └── CacheConfig.java         # Caffeine cache manager bean
```

## Authentication Flow

This application uses **magic link** (passwordless) authentication — no passwords are stored.

1. User enters their email address on the login page
2. A single-use UUID token is generated and stored in the database with a 15-minute expiry
3. An email is sent containing a link: `https://host/auth/magic-link?token={uuid}`
4. Clicking the link verifies and atomically consumes the token
5. A session is created (standard in-memory HTTP session)

## Database Schema

Schema is managed by Flyway. Migrations live in `src/main/resources/db/migration/` and follow the naming convention `V{n}__{Description}.sql`.

| Migration                               | Description                                                                               |
|-----------------------------------------|-------------------------------------------------------------------------------------------|
| `V1__create_users_table.sql`            | `users` table — UUID PK, unique email, created_at                                         |
| `V2__create_magic_link_token_table.sql` | `magic_link_token` table — single-use UUID tokens with expiry, FK to users                |
| `V3__create_url_mapping_table.sql`      | `url_mapping` table — short_code, original_url, owner_id, expires_at, click_count, status |
| `V4__create_click_event_table.sql`      | `click_event` table — short_code, clicked_at, referrer, user_agent                        |
| `V5__add_unique_active_url_per_owner.sql` | Unique partial index on `url_mapping (owner_id, original_url) WHERE status = 'ACTIVE'`  |

jOOQ type-safe classes are generated from the schema at build time into `target/generated-sources/jooq` — never edit them manually.

## Prerequisites

- Java 25+
- Docker (for PostgreSQL via Testcontainers in dev/test)
- Maven 3.9+ (or use the included `./mvnw` wrapper)

## Running Locally

Clone the repository, configure credentials, start the dev services, then run the app:

```bash
git clone https://github.com/your-org/url-shortener.git
cd url-shortener

# Create your local credentials file (see Configuration for all variables)
cp .env.example .env   # or create .env manually and populate it

# Start PostgreSQL and Mailpit — Docker Compose reads .env automatically
docker compose up -d

# Export variables so the Spring Boot app can read them, then run
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run
```

Mailpit's web UI (for inspecting the magic link emails in dev) is available at [http://localhost:8025](http://localhost:8025).

Open [http://localhost:8080](http://localhost:8080) in your browser.

## Build & Test

```bash
# Run all tests (starts Testcontainers PostgreSQL automatically)
./mvnw verify

# Build a production JAR
./mvnw package

# Run the production JAR
java -jar target/url-shortner-*.jar
```

> **Note:** No separate Maven `production` profile is needed. Vaadin 25 builds
> production-optimised assets by default with `./mvnw package`.

## Configuration

Current `src/main/resources/application.yaml`:

```yaml
spring:
  application:
    name: url-shortner

  datasource:
    url: jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    driver-class-name: org.postgresql.Driver

  mail:
    host: localhost
    port: 1025
    from: noreply@url-shortner.dev

vaadin:
  launch-browser: true

app:
  base-url: http://localhost:8080
```

### Managing credentials with `.env`

Database credentials are read from environment variables at startup. Create a `.env` file in the project root to manage them:

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_NAME=url_shortner
DB_USERNAME=postgres
DB_PASSWORD=secret
```

**Application** — Spring Boot resolves `${...}` placeholders from the process environment. Export the variables before running the app:

```bash
# Linux / macOS
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run
```

```powershell
# Windows PowerShell
Get-Content .env | ForEach-Object { if ($_ -notmatch '^#') { $k,$v = $_ -split '=',2; [System.Environment]::SetEnvironmentVariable($k,$v) } }
./mvnw spring-boot:run
```

**Docker Compose** — Docker Compose automatically reads `.env` from the project root and substitutes `${VARIABLE}` references in `docker-compose.yaml`. No extra steps are needed beyond having the file present.

| Variable      | Purpose                          | Used by                     |
|---------------|----------------------------------|-----------------------------|
| `DB_HOST`     | PostgreSQL hostname              | application                 |
| `DB_PORT`     | PostgreSQL port                  | application                 |
| `DB_NAME`     | Database name                    | application, Docker Compose |
| `DB_USERNAME` | Database username                | application, Docker Compose |
| `DB_PASSWORD` | Database password                | application, Docker Compose |

## Caching

Short code → URL lookups on the redirect path are cached in-process with **Caffeine**.
Cache entries are evicted when a short URL is deleted or expired. Annotations used:

```java
@Cacheable(value = "shortUrls", key = "#shortCode")   // on resolve
@CacheEvict(value = "shortUrls", key = "#shortCode")  // on delete/expire
```

If the application is scaled to multiple instances in the future, replacing Caffeine
with Redis provides a shared, consistent cache without application code changes
(only configuration changes).

## Testing

Integration tests use [Testcontainers](https://testcontainers.com/) with a real PostgreSQL container — no H2 in-memory database.

```bash
# Run all tests (Testcontainers starts PostgreSQL automatically)
./mvnw verify
```

Test structure:
- `@SpringBootTest` for feature-level integration tests, rooted in a shared `AbstractIntegrationTest` base class that starts the PostgreSQL container once per suite
- Mockito for unit isolation of service-layer logic

## Contributing

Before contributing, read the coding conventions:

- [jOOQ & Database conventions](.github/instructions/jooq.instructions.md)
- [Security & Authentication conventions](.github/instructions/security.instructions.md)
- [Vaadin Flow conventions](.github/instructions/vaadin.instructions.md)

Code formatting is enforced by Spotless (Palantir Java Format). Run `./mvnw spotless:check` before committing.

## License

Apache 2.0
