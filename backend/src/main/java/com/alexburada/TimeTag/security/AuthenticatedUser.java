package com.alexburada.TimeTag.security;

/**
 * Identity derived from a cryptographically verified Google ID token. This is the principal
 * placed in the SecurityContext, so controllers can trust {@code email()} as the caller's
 * real identity instead of a client-supplied parameter.
 */
public record AuthenticatedUser(String email, String name, String picture) {
}
