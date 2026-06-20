package com.alexburada.TimeTag.offering.dto;

import java.util.UUID;

/**
 * An employee shown to clients on the "Select professional" cards.
 */
public record ProfessionalResponse(
        UUID employeeId,
        String name,
        String imageUrl,
        String description
) {}
