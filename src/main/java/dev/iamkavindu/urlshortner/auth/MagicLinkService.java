package dev.iamkavindu.urlshortner.auth;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MagicLinkService {

    private static final int TOKEN_TTL_MINUTES = 15;
    private static final int RATE_LIMIT_MINUTES = 1;

    private final UserRepository userRepository;
    private final MagicLinkTokenRepository tokenRepository;
    private final JavaMailSender mailSender;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${spring.mail.from:noreply@localhost}")
    private String fromAddress;

    MagicLinkService(
            UserRepository userRepository, MagicLinkTokenRepository tokenRepository, JavaMailSender mailSender) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
    }

    /**
     * Generates a magic link token for the given email and sends a login email. No-op if a token
     * was already issued within the last minute (rate limiting). Returns the same response
     * regardless of whether the email exists, to prevent enumeration.
     */
    @Transactional
    public void requestLink(String email) {
        var user = userRepository.findOrCreate(email);
        var rateLimitSince = OffsetDateTime.now().minusMinutes(RATE_LIMIT_MINUTES);
        if (tokenRepository.hasRecentToken(user.id(), rateLimitSince)) {
            return;
        }
        var token = UUID.randomUUID();
        var expiresAt = OffsetDateTime.now().plusMinutes(TOKEN_TTL_MINUTES);
        tokenRepository.store(user.id(), token, expiresAt);
        sendMagicLinkEmail(email, token);
    }

    private void sendMagicLinkEmail(String email, UUID token) {
        var message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject("Your login link");
        message.setText("Click the link below to log in (valid for "
                + TOKEN_TTL_MINUTES
                + " minutes):\n\n"
                + baseUrl
                + "/auth/magic-link?token="
                + token
                + "\n\nIf you did not request this, you can safely ignore this email.");
        mailSender.send(message);
    }
}
