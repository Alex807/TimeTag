package com.alexburada.TimeTag.availability.dto;

import java.time.LocalDate;
import java.util.List;

public record AvailableSlotsResponse(
        LocalDate date,
        int durationMinutes,
        List<EmployeeSlots> employees
) {}
