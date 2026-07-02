package com.alexburada.TimeTag.appointment.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** Body of a reschedule request: the new start time for an existing appointment (same service + employee). */
public record RescheduleRequest(

        @NotNull(message = "New start time is required")
        Instant newStartTime
) {}
