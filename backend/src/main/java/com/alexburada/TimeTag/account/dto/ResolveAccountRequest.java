package com.alexburada.TimeTag.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Sent right after Google login to find-or-create the caller's account and
 * learn its role and phone-verification state.
 */
public record ResolveAccountRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email
) {}
