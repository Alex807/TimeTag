package com.alexburada.TimeTag.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Stateless Google-ID-token security.
 *
 * <p>Endpoint protection matrix:
 * <ul>
 *   <li>PUBLIC: only CORS preflight (OPTIONS /**). There are no other public endpoints.</li>
 *   <li>AUTHENTICATED: every other /api/** request needs a valid Google token. This covers both
 *       the "any signed-in user" routes (POST /employee-registrations, POST /upload/logo) and the
 *       owner-only routes.</li>
 *   <li>OWNERSHIP: the owner-only rules (business CRUD, registration tokens, pending-registration
 *       review) are enforced in the service layer by comparing the verified email to the business
 *       owner, which raises BusinessOwnershipException (403). Authentication just gates access.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   GoogleTokenVerifier googleTokenVerifier,
                                                   CorsConfigurationSource corsConfigurationSource)
            throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated()
                )
                // Return 401 instead of redirecting to a login page for unauthenticated requests.
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new GoogleTokenAuthFilter(googleTokenVerifier),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
