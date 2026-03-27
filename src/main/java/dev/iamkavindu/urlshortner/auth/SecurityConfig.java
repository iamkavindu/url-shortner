package dev.iamkavindu.urlshortner.auth;

import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;
import dev.iamkavindu.urlshortner.ui.LoginView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.util.matcher.RegexRequestMatcher;

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new DelegatingSecurityContextRepository(
                new HttpSessionSecurityContextRepository(), new RequestAttributeSecurityContextRepository());
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http, MagicLinkFilter magicLinkFilter, SecurityContextRepository securityContextRepository)
            throws Exception {
        http.securityContext(sc -> sc.securityContextRepository(securityContextRepository));
        http.authorizeHttpRequests(auth -> auth.requestMatchers("/auth/request-link", "/auth/magic-link")
                .permitAll()
                .requestMatchers(new RegexRequestMatcher(
                        "/(?!login$|analytics|my-links$|error$)[0-9A-Za-z]{1,11}", HttpMethod.GET.name()))
                .permitAll());
        http.addFilterBefore(magicLinkFilter, UsernamePasswordAuthenticationFilter.class);
        http.with(VaadinSecurityConfigurer.vaadin(), configurer -> {
            configurer.loginView(LoginView.class);
        });
        return http.build();
    }
}
