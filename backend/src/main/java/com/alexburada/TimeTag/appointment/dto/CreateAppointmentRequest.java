package com.alexburada.TimeTag.appointment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CreateAppointmentRequest(

        @NotNull(message = "Service id is required")
        UUID serviceId,

        @NotNull(message = "Employee id is required")
        UUID employeeId,

        @NotNull(message = "Start time is required")
        Instant startTime,

        @Size(max = 500, message = "Notes must not exceed 500 characters")
        String notes
) {}
