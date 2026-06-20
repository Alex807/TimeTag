package com.alexburada.TimeTag.availability.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * The full weekly schedule sent on save. Only the days the employee works are included; an
 * empty list clears the schedule (employee works no days). Each entry is validated, and the
 * service additionally checks start &lt; end and rejects duplicate days.
 */
public record WeeklyScheduleRequest(

        @NotNull(message = "Days are required")
        @Valid
        List<WorkingHoursUpsertRequest> days
) {}
