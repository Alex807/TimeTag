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
 *   <li>AUTHENTICATED (any signed-in user): every other /api/** request needs a valid Google token.
 *       This covers employee self-registration (POST /employee-registrations), logo upload, and the
 *       whole client booking surface — service search &amp; catalog reads (/search/services,
 *       GET /business/{id}, /businesses/{id}/services, /services/{id}/professionals,
 *       /services/{id}/available-slots) and the client's own appointments (POST /appointments,
 *       GET /appointments/me, PATCH /appointments/{id}/cancel).</li>
 *   <li>OWNERSHIP (enforced in the service layer by comparing the verified email to the business
 *       owner, raising BusinessOwnershipException 403): business CRUD, registration tokens,
 *       pending-registration review, service CRUD + staff assignment, the employee directory/description
 *       edit, working-hours, and the owner calendar (GET /employees/{id}/appointments). Authentication
 *       just gates access; the service decides who owns what.</li>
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
