package com.alexburada.TimeTag.availability.service;

import com.alexburada.TimeTag.availability.dto.WeeklyScheduleRequest;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;

import java.util.List;
import java.util.UUID;

public interface AvailabilityService {

    List<WorkingHoursResponse> getSchedule(UUID employeeId, String ownerEmail);

    List<WorkingHoursResponse> setSchedule(UUID employeeId, String ownerEmail, WeeklyScheduleRequest request);
}
