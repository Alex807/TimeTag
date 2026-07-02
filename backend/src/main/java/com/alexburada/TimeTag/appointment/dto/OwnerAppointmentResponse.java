package com.alexburada.TimeTag.appointment.dto;

import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * An appointment as seen by the business owner on the calendar — includes the client's name,
 * which the client-facing {@code AppointmentResponse} does not.
 */
public record OwnerAppointmentResponse(
        UUID id,
        UUID employeeId,
        UUID serviceId,
        String clientName,
        String clientEmail,
        String serviceName,
        Instant startTime,
        Instant endTime,
        AppointmentStatus status,
        String notes,
        Instant reminderSentAt
) {}
