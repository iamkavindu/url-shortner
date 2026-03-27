package dev.iamkavindu.urlshortner.auth;

import static org.assertj.core.api.Assertions.assertThat;

import dev.iamkavindu.urlshortner.TestcontainersConfiguration;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jooq.test.autoconfigure.JooqTest;
import org.springframework.context.annotation.Import;

@JooqTest
@Import(TestcontainersConfiguration.class)
class MagicLinkTokenRepositoryTest {

    @Autowired
    private DSLContext dsl;

    private MagicLinkTokenRepository tokenRepository;
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        tokenRepository = new MagicLinkTokenRepository(dsl);
        userRepository = new UserRepository(dsl);
    }

    @Test
    void consumeToken_validToken_returnsUserId() {
        User user = userRepository.findOrCreate("consume-valid@example.com");
        UUID token = UUID.randomUUID();
        tokenRepository.store(user.id(), token, OffsetDateTime.now().plusMinutes(15));

        var result = tokenRepository.consumeToken(token);

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(user.id());
    }

    @Test
    void consumeToken_alreadyUsedToken_returnsEmpty() {
        User user = userRepository.findOrCreate("consume-used@example.com");
        UUID token = UUID.randomUUID();
        tokenRepository.store(user.id(), token, OffsetDateTime.now().plusMinutes(15));

        tokenRepository.consumeToken(token);
        var result = tokenRepository.consumeToken(token);

        assertThat(result).isEmpty();
    }

    @Test
    void consumeToken_expiredToken_returnsEmpty() {
        User user = userRepository.findOrCreate("consume-expired@example.com");
        UUID token = UUID.randomUUID();
        tokenRepository.store(user.id(), token, OffsetDateTime.now().minusMinutes(1));

        var result = tokenRepository.consumeToken(token);

        assertThat(result).isEmpty();
    }

    @Test
    void consumeToken_nonexistentToken_returnsEmpty() {
        var result = tokenRepository.consumeToken(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    @Test
    void hasRecentToken_returnsTrueWhenRecentTokenExists() {
        User user = userRepository.findOrCreate("recent@example.com");
        tokenRepository.store(user.id(), UUID.randomUUID(), OffsetDateTime.now().plusMinutes(15));

        boolean result =
                tokenRepository.hasRecentToken(user.id(), OffsetDateTime.now().minusMinutes(1));

        assertThat(result).isTrue();
    }

    @Test
    void hasRecentToken_returnsFalseWhenNoRecentToken() {
        User user = userRepository.findOrCreate("norecent@example.com");

        boolean result =
                tokenRepository.hasRecentToken(user.id(), OffsetDateTime.now().minusMinutes(1));

        assertThat(result).isFalse();
    }
}
