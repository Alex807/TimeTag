package com.alexburada.TimeTag.offering.dto;

import com.alexburada.TimeTag.offering.enums.ServiceCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ServiceResponse(
        UUID id,
        UUID businessId,
        String name,
        String description,
        BigDecimal price,
        int durationMinutes,
        ServiceCategory category,
        boolean active,
        Instant createdAt
) {}
