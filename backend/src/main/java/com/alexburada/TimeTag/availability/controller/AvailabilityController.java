package com.alexburada.TimeTag.availability.controller;

import com.alexburada.TimeTag.availability.dto.WeeklyScheduleRequest;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.availability.service.AvailabilityService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/employees/{employeeId}/working-hours")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    /**
     * GET /api/v1/employees/{employeeId}/working-hours
     * The employee's weekly schedule (only the days they work). Owner-only.
     */
    @GetMapping
    public ResponseEntity<List<WorkingHoursResponse>> getSchedule(
            @PathVariable UUID employeeId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(availabilityService.getSchedule(employeeId, user.email()));
    }

    /**
     * PUT /api/v1/employees/{employeeId}/working-hours
     * Replace the employee's whole weekly schedule. Owner-only.
     */
    @PutMapping
    public ResponseEntity<List<WorkingHoursResponse>> setSchedule(
            @PathVariable UUID employeeId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody WeeklyScheduleRequest request
    ) {
        return ResponseEntity.ok(availabilityService.setSchedule(employeeId, user.email(), request));
    }
}
