package dev.iamkavindu.urlshortner.shorturl;

import static dev.iamkavindu.urlshortner.jooq.Tables.URL_MAPPING;

import dev.iamkavindu.urlshortner.jooq.tables.records.UrlMappingRecord;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
class ShortUrlRepository {

    private static final Logger log = LoggerFactory.getLogger(ShortUrlRepository.class);

    // 62^7 — the total number of 7-char Base62 codes
    private static final long CODE_DOMAIN = 3_521_614_606_208L;
    private static final int MAX_ATTEMPTS = 5;

    private final DSLContext dsl;

    ShortUrlRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    ShortUrl create(String originalUrl, UUID ownerId, LocalDate expiresAt) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String shortCode = hashShortCode(originalUrl, attempt);
            try {
                return dsl.transactionResult(cfg -> DSL.using(cfg)
                        .insertInto(URL_MAPPING)
                        .set(URL_MAPPING.SHORT_CODE, shortCode)
                        .set(URL_MAPPING.ORIGINAL_URL, originalUrl)
                        .set(URL_MAPPING.OWNER_ID, ownerId)
                        .set(URL_MAPPING.EXPIRES_AT, expiresAt)
                        .returning()
                        .fetchOne(ShortUrlRepository::toShortUrl));
            } catch (DuplicateKeyException e) {
                if (isDuplicateUrl(e)) {
                    throw new DuplicateUrlException(originalUrl);
                }
                log.warn(
                        "Short code collision on attempt {}/{}: code='{}', retrying",
                        attempt + 1,
                        MAX_ATTEMPTS,
                        shortCode);
                if (attempt == MAX_ATTEMPTS - 1) {
                    throw new ShortCodeCollisionException(originalUrl, MAX_ATTEMPTS, e);
                }
            }
        }
        throw new IllegalStateException("unreachable");
    }

    private static boolean isDuplicateUrl(DuplicateKeyException e) {
        Throwable cause = e;
        while (cause != null) {
            String msg = cause.getMessage();
            if (msg != null && msg.contains("uq_active_url_per_owner")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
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

    private static String hashShortCode(String url, int attempt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((url + "\0" + attempt).getBytes(StandardCharsets.UTF_8));
            long hash = ByteBuffer.wrap(digest, 0, 8).getLong();
            // Map to [1, CODE_DOMAIN - 1] — always a valid 7-char Base62 value
            long index = (hash & Long.MAX_VALUE) % (CODE_DOMAIN - 1) + 1;
            return Base62.encode(index, Base62.CODE_LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
