package com.alexburada.TimeTag.registration.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record BulkApproveRequest(
        @NotNull(message = "Business ID is required")
        UUID businessId,

        @NotNull(message = "Owner email is required")
        String ownerEmail,

        @NotEmpty(message = "At least one registration ID is required")
        List<UUID> registrationIds
) {}

