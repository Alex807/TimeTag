package com.alexburada.TimeTag.breaks.mapper;

import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.entity.BreakBlock;
import com.alexburada.TimeTag.registration.entity.Employee;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class BreakMapper {

    public BreakBlock toEntity(Employee employee, Instant startTime, Instant endTime, String reason) {
        return BreakBlock.builder()
                .employee(employee)
                .startTime(startTime)
                .endTime(endTime)
                .reason(reason)
                .build();
    }

    public BreakResponse toResponse(BreakBlock block) {
        // getEmployee().getId() reads the foreign-key off the lazy proxy without initialising the
        // whole Employee, so this is safe to call outside a transaction.
        return new BreakResponse(
                block.getId(),
                block.getEmployee().getId(),
                block.getStartTime(),
                block.getEndTime(),
                block.getReason()
        );
    }
}
