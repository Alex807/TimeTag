package com.alexburada.TimeTag.security;

import com.alexburada.TimeTag.account.AccountProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the "Authorization: Bearer &lt;Google ID token&gt;" header, verifies it, and on success
 * stores an {@link AuthenticatedUser} in the SecurityContext with a single ROLE_USER authority.
 * A missing or invalid token is simply left unauthenticated so the security chain can return 401
 * for protected routes — this filter never rejects a request itself.
 */
@RequiredArgsConstructor
public class GoogleTokenAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final GoogleTokenVerifier googleTokenVerifier;
    private final AccountProperties accountProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith(BEARER_PREFIX)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(BEARER_PREFIX.length());
            googleTokenVerifier.verify(token).ifPresent(user -> {
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(user, null, resolveAuthorities(user));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Every verified user gets ROLE_USER; emails on the configured admin allowlist additionally get
     * ROLE_ADMIN, which the security chain uses to gate {@code /api/v1/admin/**}. Per-business
     * ownership (OWNER / EMPLOYEE) is still enforced in the service layer.
     */
    private List<GrantedAuthority> resolveAuthorities(AuthenticatedUser user) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        boolean isAdmin = accountProperties.getAdminEmails().stream()
                .anyMatch(allowed -> allowed.equalsIgnoreCase(user.email()));
        if (isAdmin) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        return authorities;
    }
}
