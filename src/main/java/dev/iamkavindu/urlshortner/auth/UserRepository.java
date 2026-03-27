package dev.iamkavindu.urlshortner.auth;

import static dev.iamkavindu.urlshortner.jooq.Tables.USERS;

import dev.iamkavindu.urlshortner.jooq.tables.records.UsersRecord;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
class UserRepository {

    private final DSLContext dsl;

    UserRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    Optional<User> findById(UUID id) {
        return dsl.selectFrom(USERS).where(USERS.ID.eq(id)).fetchOptional().map(UserRepository::toUser);
    }

    Optional<User> findByEmail(String email) {
        return dsl.selectFrom(USERS)
                .where(USERS.EMAIL.eq(email))
                .fetchOptional()
                .map(UserRepository::toUser);
    }

    /**
     * Returns the existing user for this email, or creates one atomically if none exists.
     * Uses an upsert (ON CONFLICT DO UPDATE with no-op) to safely handle concurrent requests.
     */
    User findOrCreate(String email) {
        return dsl.insertInto(USERS, USERS.EMAIL)
                .values(email)
                .onConflict(USERS.EMAIL)
                .doUpdate()
                .set(USERS.CREATED_AT, USERS.CREATED_AT)
                .returning()
                .fetchOne(UserRepository::toUser);
    }

    private static User toUser(UsersRecord r) {
        return new User(r.getId(), r.getEmail());
    }
}
