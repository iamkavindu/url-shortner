package dev.iamkavindu.urlshortner.shorturl;

import static dev.iamkavindu.urlshortner.jooq.Tables.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.iamkavindu.urlshortner.TestcontainersConfiguration;
import java.time.LocalDate;
import java.util.UUID;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.context.annotation.Import;

@JooqTest
@Import(TestcontainersConfiguration.class)
class ShortUrlRepositoryTest {

    @Autowired
    private DSLContext dsl;

    private ShortUrlRepository repository;
    private UUID ownerId;

    @BeforeEach
    void setUp() {
        repository = new ShortUrlRepository(dsl);
        ownerId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(ownerId, "owner-" + ownerId + "@example.com")
                .execute();
    }

    @Test
    void create_generatesSevenCharHashBasedShortCode() {
        ShortUrl result = repository.create("https://example.com", ownerId, null);

        assertThat(result).isNotNull();
        assertThat(result.shortCode()).hasSize(7);
        assertThat(result.originalUrl()).isEqualTo("https://example.com");
        assertThat(result.status()).isEqualTo("ACTIVE");
        assertThat(result.clickCount()).isZero();
    }

    @Test
    void create_sameUrlByOwnerThrowsDuplicateUrlException() {
        repository.create("https://collision.example.com", ownerId, null);

        assertThatThrownBy(() -> repository.create("https://collision.example.com", ownerId, null))
                .isInstanceOf(DuplicateUrlException.class);
    }

    @Test
    void create_sameUrlByDifferentOwnersSucceeds() {
        UUID otherId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(otherId, "other2-" + otherId + "@example.com")
                .execute();

        ShortUrl first = repository.create("https://shared.example.com", ownerId, null);
        ShortUrl second = repository.create("https://shared.example.com", otherId, null);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    void create_withExpiry() {
        LocalDate expiresAt = LocalDate.now().plusDays(7);

        ShortUrl result = repository.create("https://example.com/path", ownerId, expiresAt);

        assertThat(result.expiresAt()).isEqualTo(expiresAt);
    }

    @Test
    void findByShortCode_returnsCreatedUrl() {
        ShortUrl created = repository.create("https://example.com/find", ownerId, null);

        var found = repository.findByShortCode(created.shortCode());

        assertThat(found).isPresent();
        assertThat(found.get().originalUrl()).isEqualTo("https://example.com/find");
    }

    @Test
    void findByShortCode_returnsEmptyForUnknownCode() {
        var found = repository.findByShortCode("nonexistent");

        assertThat(found).isEmpty();
    }

    @Test
    void findByOwner_returnsOwnedUrls() {
        repository.create("https://example.com/a", ownerId, null);
        repository.create("https://example.com/b", ownerId, null);

        var results = repository.findByOwner(ownerId);

        assertThat(results).hasSize(2);
    }

    @Test
    void findByOwner_doesNotReturnOtherUsersUrls() {
        UUID otherId = UUID.randomUUID();
        dsl.insertInto(USERS, USERS.ID, USERS.EMAIL)
                .values(otherId, "other-" + otherId + "@example.com")
                .execute();
        repository.create("https://example.com/mine", ownerId, null);
        repository.create("https://example.com/yours", otherId, null);

        var results = repository.findByOwner(ownerId);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().originalUrl()).isEqualTo("https://example.com/mine");
    }

    @Test
    void deleteById_removesUrl() {
        ShortUrl created = repository.create("https://example.com/delete", ownerId, null);

        repository.deleteById(created.id());

        assertThat(repository.findByShortCode(created.shortCode())).isEmpty();
    }

    @Test
    void expireById_setsExpiredStatus() {
        ShortUrl created = repository.create("https://example.com/expire", ownerId, null);

        repository.expireById(created.id());

        var found = repository.findByShortCode(created.shortCode());
        assertThat(found).isPresent();
        assertThat(found.get().status()).isEqualTo("EXPIRED");
    }
}
