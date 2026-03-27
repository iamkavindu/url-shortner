package dev.iamkavindu.urlshortner.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MagicLinkServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private MagicLinkTokenRepository tokenRepository;

    @Mock
    private JavaMailSender mailSender;

    private MagicLinkService service;

    @BeforeEach
    void setUp() {
        service = new MagicLinkService(userRepository, tokenRepository, mailSender);
        ReflectionTestUtils.setField(service, "baseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(service, "fromAddress", "noreply@test.com");
    }

    @Test
    void requestLink_createsTokenAndSendsEmail() {
        var user = new User(UUID.randomUUID(), "user@example.com");
        when(userRepository.findOrCreate("user@example.com")).thenReturn(user);
        when(tokenRepository.hasRecentToken(eq(user.id()), any(OffsetDateTime.class)))
                .thenReturn(false);

        service.requestLink("user@example.com");

        verify(tokenRepository).store(eq(user.id()), any(UUID.class), any(OffsetDateTime.class));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void requestLink_rateLimited_doesNotSendEmail() {
        var user = new User(UUID.randomUUID(), "ratelimited@example.com");
        when(userRepository.findOrCreate("ratelimited@example.com")).thenReturn(user);
        when(tokenRepository.hasRecentToken(eq(user.id()), any(OffsetDateTime.class)))
                .thenReturn(true);

        service.requestLink("ratelimited@example.com");

        verify(tokenRepository, never()).store(any(), any(), any());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void requestLink_alwaysCallsFindOrCreate() {
        var user = new User(UUID.randomUUID(), "any@example.com");
        when(userRepository.findOrCreate("any@example.com")).thenReturn(user);
        when(tokenRepository.hasRecentToken(eq(user.id()), any(OffsetDateTime.class)))
                .thenReturn(false);

        service.requestLink("any@example.com");

        verify(userRepository).findOrCreate("any@example.com");
    }
}
