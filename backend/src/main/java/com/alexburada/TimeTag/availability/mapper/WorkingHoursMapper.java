package com.alexburada.TimeTag.availability.mapper;

import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.availability.dto.WorkingHoursUpsertRequest;
import com.alexburada.TimeTag.availability.entity.WorkingHours;
import com.alexburada.TimeTag.registration.entity.Employee;
import org.springframework.stereotype.Component;

@Component
public class WorkingHoursMapper {

    public WorkingHours toEntity(Employee employee, WorkingHoursUpsertRequest request) {
        return WorkingHours.builder()
                .employee(employee)
                .dayOfWeek(request.dayOfWeek())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .build();
    }

    public WorkingHoursResponse toResponse(WorkingHours workingHours) {
        return new WorkingHoursResponse(
                workingHours.getId(),
                workingHours.getEmployee().getId(),
                workingHours.getDayOfWeek(),
                workingHours.getStartTime(),
                workingHours.getEndTime()
        );
    }
}
