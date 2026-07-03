package com.alexburada.TimeTag.appointment.controller;

import com.alexburada.TimeTag.appointment.dto.AppointmentResponse;
import com.alexburada.TimeTag.appointment.dto.CreateAppointmentRequest;
import com.alexburada.TimeTag.appointment.dto.RescheduleRequest;
import com.alexburada.TimeTag.appointment.service.AppointmentService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    /**
     * POST /api/v1/appointments
     * The authenticated client books a service with an employee at a chosen start time.
     */
    @PostMapping
    public ResponseEntity<AppointmentResponse> createAppointment(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateAppointmentRequest request
    ) {
        AppointmentResponse response = appointmentService.createAppointment(request, user.email(), user.name());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/v1/appointments/me
     * The authenticated client's own appointments, newest first.
     */
    @GetMapping("/me")
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments(
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(appointmentService.getMyAppointments(user.email()));
    }

    /**
     * GET /api/v1/appointments/{id}
     * One of the authenticated client's own appointments (for the detail page). The literal "/me"
     * mapping above takes precedence, so this only matches a real id.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AppointmentResponse> getAppointment(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(appointmentService.getMyAppointment(id, user.email()));
    }

    /**
     * PATCH /api/v1/appointments/{id}/cancel
     * Cancel one of the caller's own confirmed appointments.
     */
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelAppointment(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        appointmentService.cancelAppointment(id, user.email());
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /api/v1/appointments/{id}/reschedule
     * The authenticated client moves one of their own confirmed appointments to a new start time.
     */
    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentResponse> rescheduleAppointment(
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(
                appointmentService.rescheduleAppointment(id, request.newStartTime(), user.email()));
    }
}
