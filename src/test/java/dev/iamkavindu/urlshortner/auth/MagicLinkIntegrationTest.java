package dev.iamkavindu.urlshortner.auth;

import static dev.iamkavindu.urlshortner.jooq.Tables.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;

import dev.iamkavindu.urlshortner.AbstractIntegrationTest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class MagicLinkIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DSLContext dsl;

    @Test
    void validToken_authenticatesAndRedirectsToHome() {
        UUID userId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(userId, "valid-int-" + UUID.randomUUID() + "@example.com")
                .execute();

        UUID token = UUID.randomUUID();
        dsl.insertInto(MAGIC_LINK_TOKEN)
                .set(MAGIC_LINK_TOKEN.TOKEN, token)
                .set(MAGIC_LINK_TOKEN.USER_ID, userId)
                .set(MAGIC_LINK_TOKEN.EXPIRES_AT, OffsetDateTime.now().plusMinutes(15))
                .execute();

        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=" + token)
                .then()
                .statusCode(302)
                .header("Location", endsWith("/"));
    }

    @Test
    void nonexistentToken_redirectsToLoginError() {
        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=" + UUID.randomUUID())
                .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));
    }

    @Test
    void malformedToken_redirectsToLoginError() {
        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=not-a-uuid")
                .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));
    }

    @Test
    void missingToken_redirectsToLoginError() {
        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link")
                .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));
    }

    @Test
    void alreadyUsedToken_redirectsToLoginError() {
        UUID userId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(userId, "used-int-" + UUID.randomUUID() + "@example.com")
                .execute();

        UUID token = UUID.randomUUID();
        dsl.insertInto(MAGIC_LINK_TOKEN)
                .set(MAGIC_LINK_TOKEN.TOKEN, token)
                .set(MAGIC_LINK_TOKEN.USER_ID, userId)
                .set(MAGIC_LINK_TOKEN.EXPIRES_AT, OffsetDateTime.now().plusMinutes(15))
                .set(MAGIC_LINK_TOKEN.USED, true)
                .execute();

        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=" + token)
                .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));
    }

    @Test
    void expiredToken_redirectsToLoginError() {
        UUID userId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(userId, "expired-int-" + UUID.randomUUID() + "@example.com")
                .execute();

        UUID token = UUID.randomUUID();
        dsl.insertInto(MAGIC_LINK_TOKEN)
                .set(MAGIC_LINK_TOKEN.TOKEN, token)
                .set(MAGIC_LINK_TOKEN.USER_ID, userId)
                .set(MAGIC_LINK_TOKEN.EXPIRES_AT, OffsetDateTime.now().minusMinutes(1))
                .execute();

        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=" + token)
                .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));
    }

    @Test
    void tokenCanOnlyBeUsedOnce() {
        UUID userId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(userId, "once-int-" + UUID.randomUUID() + "@example.com")
                .execute();

        UUID token = UUID.randomUUID();
        dsl.insertInto(MAGIC_LINK_TOKEN)
                .set(MAGIC_LINK_TOKEN.TOKEN, token)
                .set(MAGIC_LINK_TOKEN.USER_ID, userId)
                .set(MAGIC_LINK_TOKEN.EXPIRES_AT, OffsetDateTime.now().plusMinutes(15))
                .execute();

        // First use succeeds
        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=" + token)
                .then()
                .statusCode(302)
                .header("Location", endsWith("/"));

        // Second use fails
        given().redirects()
                .follow(false)
                .when()
                .get("/auth/magic-link?token=" + token)
                .then()
                .statusCode(302)
                .header("Location", endsWith("/login?error"));
    }
}
