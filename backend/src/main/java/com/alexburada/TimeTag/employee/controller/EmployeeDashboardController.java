package com.alexburada.TimeTag.employee.controller;

import com.alexburada.TimeTag.appointment.config.AppointmentJobProperties;
import com.alexburada.TimeTag.appointment.dto.OwnerAppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.ReminderResponse;
import com.alexburada.TimeTag.availability.dto.WorkingHoursResponse;
import com.alexburada.TimeTag.breaks.dto.BreakResponse;
import com.alexburada.TimeTag.breaks.dto.CreateBreakRequest;
import com.alexburada.TimeTag.employee.dto.EmployeeMembershipResponse;
import com.alexburada.TimeTag.employee.dto.ReminderSettingsResponse;
import com.alexburada.TimeTag.employee.service.EmployeeSelfService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * The signed-in employee's own dashboard. Every endpoint operates on "me" — the caller derived from the
 * verified Google token. The {@code employeeId} query param selects which business (membership) to act
 * on; the service verifies it belongs to the caller, so an employee can only ever see/manage their own
 * schedule, appointments and breaks.
 */
@RestController
@RequestMapping("/api/v1/employees/me")
@RequiredArgsConstructor
public class EmployeeDashboardController {

    private final EmployeeSelfService employeeSelfService;
    private final AppointmentJobProperties jobProperties;

    /** GET /api/v1/employees/me — the businesses the caller works at (the switcher + header). */
    @GetMapping
    public ResponseEntity<List<EmployeeMembershipResponse>> getMyMemberships(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(employeeSelfService.getMyMemberships(user.email()));
    }

    /** GET /api/v1/employees/me/working-hours?employeeId= — read-only weekly schedule. */
    @GetMapping("/working-hours")
    public ResponseEntity<List<WorkingHoursResponse>> getMyWorkingHours(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID employeeId) {
        return ResponseEntity.ok(employeeSelfService.getMyWorkingHours(user.email(), employeeId));
    }

    /** GET /api/v1/employees/me/appointments?employeeId=&weekStart=YYYY-MM-DD — confirmed, that week. */
    @GetMapping("/appointments")
    public ResponseEntity<List<OwnerAppointmentResponse>> getMyAppointments(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return ResponseEntity.ok(employeeSelfService.getMyAppointments(user.email(), employeeId, weekStart));
    }

    /** POST /api/v1/employees/me/appointments/{appointmentId}/reminder?employeeId= — email the client a reminder. */
    @PostMapping("/appointments/{appointmentId}/reminder")
    public ResponseEntity<ReminderResponse> sendAppointmentReminder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID employeeId,
            @PathVariable UUID appointmentId) {
        return ResponseEntity.ok(employeeSelfService.sendAppointmentReminder(user.email(), employeeId, appointmentId));
    }

    /**
     * GET /api/v1/employees/me/reminder-settings — reminder config the dashboard mirrors (currently the
     * resend cooldown). Static config, so it reads the properties bean directly rather than the service.
     */
    @GetMapping("/reminder-settings")
    public ResponseEntity<ReminderSettingsResponse> getReminderSettings() {
        return ResponseEntity.ok(new ReminderSettingsResponse(jobProperties.getReminderCooldownMinutes()));
    }

    /** GET /api/v1/employees/me/breaks?employeeId=&weekStart=YYYY-MM-DD — breaks overlapping that week. */
    @GetMapping("/breaks")
    public ResponseEntity<List<BreakResponse>> getMyBreaks(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return ResponseEntity.ok(employeeSelfService.getMyBreaks(user.email(), employeeId, weekStart));
    }

    /** POST /api/v1/employees/me/breaks?employeeId= — add a break to the caller's calendar. */
    @PostMapping("/breaks")
    public ResponseEntity<BreakResponse> createMyBreak(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID employeeId,
            @Valid @RequestBody CreateBreakRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(employeeSelfService.createMyBreak(user.email(), employeeId, request));
    }

    /** DELETE /api/v1/employees/me/breaks/{breakId}?employeeId= — remove one of the caller's breaks. */
    @DeleteMapping("/breaks/{breakId}")
    public ResponseEntity<Void> deleteMyBreak(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID employeeId,
            @PathVariable UUID breakId) {
        employeeSelfService.deleteMyBreak(user.email(), employeeId, breakId);
        return ResponseEntity.noContent().build();
    }
}
