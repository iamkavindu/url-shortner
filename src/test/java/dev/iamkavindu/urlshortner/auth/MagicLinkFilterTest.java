package dev.iamkavindu.urlshortner.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import jakarta.servlet.FilterChain;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.context.SecurityContextRepository;

@ExtendWith(MockitoExtension.class)
class MagicLinkFilterTest {

    @Mock
    private MagicLinkTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityContextRepository securityContextRepository;

    @Mock
    private FilterChain filterChain;

    private MagicLinkFilter filter;

    @BeforeEach
    void setUp() {
        filter = new MagicLinkFilter(tokenRepository, userRepository, securityContextRepository);
    }

    @Test
    void nonMagicLinkPath_continuesFilterChain() throws Exception {
        var request = new MockHttpServletRequest("GET", "/some/other/path");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(tokenRepository);
    }

    @Test
    void missingTokenParam_redirectsToLoginError() throws Exception {
        var request = new MockHttpServletRequest("GET", "/auth/magic-link");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?error");
        verifyNoInteractions(filterChain);
    }

    @Test
    void malformedToken_redirectsToLoginError() throws Exception {
        var request = new MockHttpServletRequest("GET", "/auth/magic-link");
        request.setParameter("token", "not-a-uuid");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?error");
        verifyNoInteractions(filterChain);
    }

    @Test
    void invalidToken_redirectsToLoginError() throws Exception {
        UUID token = UUID.randomUUID();
        var request = new MockHttpServletRequest("GET", "/auth/magic-link");
        request.setParameter("token", token.toString());
        var response = new MockHttpServletResponse();

        when(tokenRepository.consumeToken(token)).thenReturn(Optional.empty());

        filter.doFilter(request, response, filterChain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?error");
        verifyNoInteractions(filterChain);
    }

    @Test
    void validToken_userNotFound_redirectsToLoginError() throws Exception {
        UUID token = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        var request = new MockHttpServletRequest("GET", "/auth/magic-link");
        request.setParameter("token", token.toString());
        var response = new MockHttpServletResponse();

        when(tokenRepository.consumeToken(token)).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        filter.doFilter(request, response, filterChain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?error");
        verifyNoInteractions(filterChain);
    }

    @Test
    void validToken_authenticatesAndRedirects() throws Exception {
        UUID token = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        var user = new User(userId, "valid@example.com");
        var request = new MockHttpServletRequest("GET", "/auth/magic-link");
        request.setParameter("token", token.toString());
        var response = new MockHttpServletResponse();

        when(tokenRepository.consumeToken(token)).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        filter.doFilter(request, response, filterChain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/");
        verify(securityContextRepository).saveContext(any(), eq(request), eq(response));
        verifyNoInteractions(filterChain);
    }
}
