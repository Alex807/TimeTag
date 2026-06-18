package com.alexburada.TimeTag.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Verifies Google ID tokens. The underlying GoogleIdTokenVerifier checks the signature,
 * issuer, audience (our client id) and expiry, so a token that passes is genuinely Google's.
 */
@Service
@Slf4j
public class GoogleTokenVerifier {

    private final GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifier(GoogleProperties googleProperties) {
        this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                .setAudience(List.of(googleProperties.clientId()))
                .build();
    }

    public Optional<AuthenticatedUser> verify(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        try {
            GoogleIdToken idToken = verifier.verify(rawToken);
            if (idToken == null) {
                return Optional.empty();
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();
            if (email == null || email.isBlank()) {
                return Optional.empty();
            }

            String name = (String) payload.get("name");
            String picture = (String) payload.get("picture");
            return Optional.of(new AuthenticatedUser(email, name, picture));
        } catch (Exception e) {
            // Malformed token, expired, wrong audience, or network failure fetching Google's
            // certificates — treat all as "not authenticated" rather than failing the request.
            log.debug("Google ID token verification failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
