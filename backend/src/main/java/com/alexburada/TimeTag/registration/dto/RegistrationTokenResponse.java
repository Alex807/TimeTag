package com.alexburada.TimeTag.registration.dto;

import java.time.Instant;
import java.util.UUID;

public record RegistrationTokenResponse(
        UUID id,
        UUID businessId,
        String tokenValue,
        int maxUses,
        int usedCount,
        boolean active,
        Instant createdAt
) {}

