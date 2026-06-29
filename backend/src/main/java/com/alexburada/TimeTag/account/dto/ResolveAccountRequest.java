package com.alexburada.TimeTag.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Sent right after Google login to find-or-create the caller's account and learn its role and
 * phone-verification state. The optional name/picture come from the Google token and are used to
 * seed the profile on first login only (they never overwrite a value the user has since edited).
 */
public record ResolveAccountRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email,

        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @Size(max = 512, message = "Picture URL must not exceed 512 characters")
        String picture
) {}
