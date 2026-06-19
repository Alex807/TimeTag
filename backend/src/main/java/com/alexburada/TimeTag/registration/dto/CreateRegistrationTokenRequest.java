package com.alexburada.TimeTag.registration.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateRegistrationTokenRequest(
        @NotNull(message = "Business ID is required")
        UUID businessId,

        @Min(value = 1, message = "Max uses must be at least 1")
        int maxUses
) {}

