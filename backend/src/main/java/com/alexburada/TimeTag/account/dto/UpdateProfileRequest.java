package com.alexburada.TimeTag.account.dto;

import jakarta.validation.constraints.Size;

/**
 * Edits to the caller's own profile. Phone is changed via the verification flow and the avatar via
 * the avatar endpoints, so neither is here.
 */
public record UpdateProfileRequest(
        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @Size(max = 512, message = "Description must not exceed 512 characters")
        String description
) {}
