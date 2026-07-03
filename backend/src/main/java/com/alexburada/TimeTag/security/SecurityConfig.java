package com.alexburada.TimeTag.security;

import com.alexburada.TimeTag.account.AccountProperties;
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
 *   <li>PUBLIC (no token): CORS preflight (OPTIONS /**) and the client discovery surface —
 *       GET /categories, GET /locations, GET /search/services, GET /services/suggestions,
 *       GET /business/{id}, GET /businesses/{id}/services, GET /services/{id}/professionals.
 *       These let anonymous visitors search and browse; only GET is opened, so owner writes under
 *       the same prefixes stay protected.</li>
 *   <li>AUTHENTICATED (any signed-in user): every other /api/** request needs a valid Google token.
 *       This covers employee self-registration (POST /employee-registrations), logo upload, the
 *       booking actions (POST /appointments, GET /appointments/me, PATCH /appointments/{id}/cancel)
 *       and the availability slot engine (GET /services/{id}/available-slots).</li>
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
                                                   CorsConfigurationSource corsConfigurationSource,
                                                   AccountProperties accountProperties)
            throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Public client discovery surface — anonymous visitors can search & browse.
                        // Scoped to GET so owner write operations under the same prefixes stay protected.
                        .requestMatchers(HttpMethod.GET, "/api/v1/categories").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/locations").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/search/services").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/services/suggestions").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/business/{id}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/{businessId}/services").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/services/{serviceId}/professionals").permitAll()
                        // Public ratings so anonymous visitors see them while browsing/searching.
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/{businessId}/reviews").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/{businessId}/reviews/summary").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/businesses/{businessId}/professionals/reviews/summary").permitAll()
                        // Admin surface — only allowlisted admins (granted ROLE_ADMIN in the auth filter).
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                // Return 401 instead of redirecting to a login page for unauthenticated requests.
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new GoogleTokenAuthFilter(googleTokenVerifier, accountProperties),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
