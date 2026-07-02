package com.alexburada.TimeTag.appointment.controller;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.RescheduleRequest;
import com.alexburada.TimeTag.appointment.service.AppointmentService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class OwnerCalendarController {

    private final AppointmentService appointmentService;

    /**
     * GET /api/v1/employees/{employeeId}/appointments?weekStart=YYYY-MM-DD
     * The employee's confirmed appointments for that week. Owner-only (ownership checked in service).
     */
    @GetMapping("/api/v1/employees/{employeeId}/appointments")
    public ResponseEntity<List<OwnerAppointmentResponse>> getEmployeeCalendar(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(appointmentService.getEmployeeCalendar(employeeId, user.email(), weekStart));
    }

    /**
     * PATCH /api/v1/owner/appointments/{appointmentId}/reschedule
     * The owner moves a confirmed appointment in a business they own to a new start time.
     * Ownership is checked in the service.
     */
    @PatchMapping("/api/v1/owner/appointments/{appointmentId}/reschedule")
    public ResponseEntity<AppointmentResponse> rescheduleAppointment(
            @PathVariable UUID appointmentId,
            @Valid @RequestBody RescheduleRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(
                appointmentService.rescheduleAppointmentAsOwner(appointmentId, request.newStartTime(), user.email()));
    }
}
