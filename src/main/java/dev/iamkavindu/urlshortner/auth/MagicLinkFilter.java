package dev.iamkavindu.urlshortner.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class MagicLinkFilter extends OncePerRequestFilter {

    private static final String MAGIC_LINK_PATH = "/auth/magic-link";

    private final MagicLinkTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    MagicLinkFilter(
            MagicLinkTokenRepository tokenRepository,
            UserRepository userRepository,
            SecurityContextRepository securityContextRepository) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!MAGIC_LINK_PATH.equals(request.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }

        String tokenParam = request.getParameter("token");
        if (tokenParam == null) {
            response.sendRedirect("/login?error");
            return;
        }

        UUID token;
        try {
            token = UUID.fromString(tokenParam);
        } catch (IllegalArgumentException e) {
            response.sendRedirect("/login?error");
            return;
        }

        var userIdOpt = tokenRepository.consumeToken(token);
        if (userIdOpt.isEmpty()) {
            response.sendRedirect("/login?error");
            return;
        }

        var userOpt = userRepository.findById(userIdOpt.get());
        if (userOpt.isEmpty()) {
            response.sendRedirect("/login?error");
            return;
        }

        var user = userOpt.get();
        var auth = UsernamePasswordAuthenticationToken.authenticated(user, null, List.of());
        SecurityContext sc = SecurityContextHolder.createEmptyContext();
        sc.setAuthentication(auth);
        SecurityContextHolder.setContext(sc);
        securityContextRepository.saveContext(sc, request, response);

        response.sendRedirect("/");
    }
}
