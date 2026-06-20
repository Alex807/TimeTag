package com.alexburada.TimeTag.availability.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The bookable start times for one employee on a date. Each slot is the UTC start instant of a
 * candidate appointment.
 */
public record EmployeeSlots(
        UUID employeeId,
        String employeeName,
        List<Instant> slots
) {}
