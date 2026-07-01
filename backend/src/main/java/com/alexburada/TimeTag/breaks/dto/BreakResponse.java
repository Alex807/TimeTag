package com.alexburada.TimeTag.breaks.dto;

import java.time.Instant;
import java.util.UUID;

public record BreakResponse(
        UUID id,
        UUID employeeId,
        Instant startTime,
        Instant endTime,
        String reason
) {}
