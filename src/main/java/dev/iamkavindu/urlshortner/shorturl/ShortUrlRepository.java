package dev.iamkavindu.urlshortner.shorturl;

import static dev.iamkavindu.urlshortner.jooq.Tables.URL_MAPPING;

import dev.iamkavindu.urlshortner.jooq.tables.records.UrlMappingRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
class ShortUrlRepository {

    private final DSLContext dsl;

    ShortUrlRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    ShortUrl create(String originalUrl, UUID ownerId, LocalDate expiresAt) {
        UrlMappingRecord record = dsl.insertInto(URL_MAPPING)
                .set(URL_MAPPING.ORIGINAL_URL, originalUrl)
                .set(URL_MAPPING.OWNER_ID, ownerId)
                .set(URL_MAPPING.EXPIRES_AT, expiresAt)
                .returning(URL_MAPPING.ID)
                .fetchOne();
        Long id = Objects.requireNonNull(record).getId();

        String shortCode = Base62.encode(id);
        dsl.update(URL_MAPPING)
                .set(URL_MAPPING.SHORT_CODE, shortCode)
                .where(URL_MAPPING.ID.eq(id))
                .execute();

        return dsl.selectFrom(URL_MAPPING).where(URL_MAPPING.ID.eq(id)).fetchOne(ShortUrlRepository::toShortUrl);
    }

    List<ShortUrl> findByOwner(UUID ownerId) {
        return dsl.selectFrom(URL_MAPPING)
                .where(URL_MAPPING.OWNER_ID.eq(ownerId))
                .orderBy(URL_MAPPING.CREATED_AT.desc())
                .fetch(ShortUrlRepository::toShortUrl);
    }

    Optional<ShortUrl> findByShortCode(String shortCode) {
        return dsl.selectFrom(URL_MAPPING)
                .where(URL_MAPPING.SHORT_CODE.eq(shortCode))
                .fetchOptional(ShortUrlRepository::toShortUrl);
    }

    void deleteById(long id) {
        dsl.deleteFrom(URL_MAPPING).where(URL_MAPPING.ID.eq(id)).execute();
    }

    void expireById(long id) {
        dsl.update(URL_MAPPING)
                .set(URL_MAPPING.STATUS, "EXPIRED")
                .where(URL_MAPPING.ID.eq(id))
                .execute();
    }

    private static ShortUrl toShortUrl(UrlMappingRecord r) {
        return new ShortUrl(
                r.getId(),
                r.getShortCode(),
                r.getOriginalUrl(),
                r.getCreatedAt(),
                r.getExpiresAt(),
                r.getClickCount(),
                r.getStatus());
    }
}
