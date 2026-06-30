package com.alexburada.TimeTag.account.dto;

import jakarta.validation.constraints.Size;

/**
 * Sent right after Google login to seed the caller's profile. The identity (email) is taken from the
 * verified Google token, never from this body — so the optional name/picture here are just display
 * seeds the backend applies on first login only (they never overwrite a value the user has since edited).
 */
public record ResolveAccountRequest(
        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @Size(max = 512, message = "Picture URL must not exceed 512 characters")
        String picture
) {}
