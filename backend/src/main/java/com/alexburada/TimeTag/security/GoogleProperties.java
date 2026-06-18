package com.alexburada.TimeTag.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Google OAuth client id (google.client-id), supplied via the GOOGLE_CLIENT_ID environment
 * variable. Used as the expected audience when verifying incoming Google ID tokens.
 */
@ConfigurationProperties(prefix = "google")
public record GoogleProperties(String clientId) {
}
