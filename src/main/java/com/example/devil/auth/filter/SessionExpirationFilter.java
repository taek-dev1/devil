package com.example.devil.auth.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

public class SessionExpirationFilter extends OncePerRequestFilter {

    private static final Duration SESSION_DURATION = Duration.ofDays(30);

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        HttpSession session = request.getSession(false);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (session != null
                && authentication != null
                && authentication.getPrincipal() instanceof OidcUser) {

            Object loginTime = session.getAttribute("LOGIN_TIME");

            if (!(loginTime instanceof Instant)
                    || !Instant.now().isBefore(
                    ((Instant) loginTime).plus(SESSION_DURATION))) {

                new SecurityContextLogoutHandler()
                        .logout(request, response, authentication);
            }
        }

        filterChain.doFilter(request, response);
    }
}