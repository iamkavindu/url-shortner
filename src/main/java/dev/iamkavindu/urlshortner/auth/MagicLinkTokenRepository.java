package dev.iamkavindu.urlshortner.auth;

import static dev.iamkavindu.urlshortner.jooq.Tables.MAGIC_LINK_TOKEN;

import dev.iamkavindu.urlshortner.jooq.tables.records.MagicLinkTokenRecord;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
class MagicLinkTokenRepository {

    private final DSLContext dsl;

    MagicLinkTokenRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    void store(UUID userId, UUID token, OffsetDateTime expiresAt) {
        dsl.insertInto(MAGIC_LINK_TOKEN)
                .set(MAGIC_LINK_TOKEN.TOKEN, token)
                .set(MAGIC_LINK_TOKEN.USER_ID, userId)
                .set(MAGIC_LINK_TOKEN.EXPIRES_AT, expiresAt)
                .execute();
    }

    /**
     * Returns the user_id if the token is valid (unused and not expired), and atomically marks it
     * as used. Returns empty if the token doesn't exist, was already used, or has expired.
     */
    Optional<UUID> consumeToken(UUID token) {
        MagicLinkTokenRecord record = dsl.update(MAGIC_LINK_TOKEN)
                .set(MAGIC_LINK_TOKEN.USED, true)
                .where(MAGIC_LINK_TOKEN
                        .TOKEN
                        .eq(token)
                        .and(MAGIC_LINK_TOKEN.USED.isFalse())
                        .and(MAGIC_LINK_TOKEN.EXPIRES_AT.greaterThan(OffsetDateTime.now())))
                .returning()
                .fetchOne();
        return Optional.ofNullable(record).map(MagicLinkTokenRecord::getUserId);
    }

    boolean hasRecentToken(UUID userId, OffsetDateTime since) {
        return dsl.fetchExists(dsl.selectFrom(MAGIC_LINK_TOKEN)
                .where(MAGIC_LINK_TOKEN.USER_ID.eq(userId).and(MAGIC_LINK_TOKEN.CREATED_AT.greaterThan(since))));
    }
}
