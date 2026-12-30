package com.example.devil.auth.config;

import com.example.devil.auth.filter.SessionExpirationFilter;
import com.example.devil.auth.service.GoogleOidcUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.context.SecurityContextHolderFilter;

import java.time.Instant;

@Configuration
public class SecurityConfig {

    private final GoogleOidcUserService googleOidcUserService;

    public SecurityConfig(GoogleOidcUserService googleOidcUserService) {
        this.googleOidcUserService = googleOidcUserService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${devil.frontend-url}") String frontendUrl
    ) throws Exception {

        http
                .addFilterAfter(
                        new SessionExpirationFilter(),
                        SecurityContextHolderFilter.class
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/error", "/oauth2/**", "/login/**").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/auth/me",
                                "/api/auth/csrf",
                                "/api/rooms",
                                "/api/rooms/*",
                                "/ws/rooms/*").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/rooms",
                                "/api/rooms/*/join",
                                "/api/rooms/*/leave",
                                "/api/rooms/*/start").permitAll()
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/rooms/*/settings").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(googleOidcUserService))
                        .successHandler((request, response, authentication) -> {
                            request.getSession().setAttribute(
                                    "LOGIN_TIME", Instant.now()
                            );

                            SavedRequestAwareAuthenticationSuccessHandler handler =
                                    new SavedRequestAwareAuthenticationSuccessHandler();

                            handler.setDefaultTargetUrl(frontendUrl);
                            handler.setAlwaysUseDefaultTargetUrl(true);

                            handler.onAuthenticationSuccess(
                                    request, response, authentication
                            );
                        })
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("SESSION")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(204))
                );

        return http.build();
    }
}