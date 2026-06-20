package com.alexburada.TimeTag.registration.dto;

import java.time.Instant;
import java.util.UUID;

public record EmployeeResponse(
        UUID id,
        UUID businessId,
        String name,
        String imageUrl,
        String email,
        String description,
        Instant createdAt
) {}

