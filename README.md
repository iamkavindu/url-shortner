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

jOOQ type-safe classes are generated from the schema at build time into `target/generated-sources/jooq` — never edit them manually.

## Prerequisites

- Java 25+
- Docker (for PostgreSQL via Testcontainers in dev/test)
- Maven 3.9+ (or use the included `./mvnw` wrapper)

## Running Locally

Clone the repository, start the dev services via Docker Compose, then run the app:

```bash
git clone https://github.com/your-org/url-shortener.git
cd url-shortener

# Start PostgreSQL and Mailpit (SMTP)
docker compose up -d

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
    url: jdbc:postgresql://localhost:5432/url_shortner
    username: postgres
    password: secret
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

For a full deployment, override the default values using [Spring Boot relaxed binding](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.typesafe-configuration-properties.relaxed-binding.environment-variables) environment variables:

| Environment Variable          | `application.yaml` key          | Purpose                                               |
|-------------------------------|---------------------------------|-------------------------------------------------------|
| `SPRING_DATASOURCE_URL`       | `spring.datasource.url`         | JDBC URL for the PostgreSQL database                  |
| `SPRING_DATASOURCE_USERNAME`  | `spring.datasource.username`    | Database username                                     |
| `SPRING_DATASOURCE_PASSWORD`  | `spring.datasource.password`    | Database password                                     |
| `SPRING_MAIL_HOST`            | `spring.mail.host`              | SMTP server hostname                                  |
| `SPRING_MAIL_PORT`            | `spring.mail.port`              | SMTP server port                                      |
| `SPRING_MAIL_FROM`            | `spring.mail.from`              | From address used in login emails                     |
| `APP_BASE_URL`                | `app.base-url`                  | Public base URL for magic link generation             |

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
