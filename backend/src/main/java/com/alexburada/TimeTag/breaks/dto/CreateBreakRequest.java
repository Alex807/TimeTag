package com.alexburada.TimeTag.breaks.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request to add a break to the caller's own calendar. Times are UTC instants. */
public record CreateBreakRequest(
        @NotNull(message = "Start time is required")
        Instant startTime,

        @NotNull(message = "End time is required")
        Instant endTime,

        @Size(max = 200, message = "Reason must not exceed 200 characters")
        String reason
) {}
