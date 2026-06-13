package com.alexburada.TimeTag.registration.dto;

import com.alexburada.TimeTag.registration.enums.RegistrationStatus;

import java.time.Instant;
import java.util.UUID;

public record PendingRegistrationResponse(
        UUID id,
        UUID businessId,
        UUID registrationTokenId,
        String employeeName,
        String employeeImage,
        String employeeEmail,
        RegistrationStatus status,
        Instant createdAt,
        Instant updatedAt
) {}

