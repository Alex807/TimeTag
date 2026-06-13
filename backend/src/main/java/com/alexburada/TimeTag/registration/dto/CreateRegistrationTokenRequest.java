package com.alexburada.TimeTag.registration.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateRegistrationTokenRequest(
        @NotNull(message = "Business ID is required")
        UUID businessId,

        @Email(message = "Owner email must be valid")
        @NotNull(message = "Owner email is required")
        String ownerEmail,

        @Min(value = 1, message = "Max uses must be at least 1")
        int maxUses
) {}

