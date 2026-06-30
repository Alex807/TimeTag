package com.alexburada.TimeTag.appointment.dto;

import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AppointmentResponse(
        UUID id,
        UUID businessId,
        String businessName,
        UUID serviceId,
        String serviceName,
        BigDecimal price,
        UUID employeeId,
        String employeeName,
        Instant startTime,
        Instant endTime,
        AppointmentStatus status,
        String notes,
        Instant createdAt,
        /** True when the assigned professional has since been removed from their business. */
        boolean professionalRemoved
) {}
