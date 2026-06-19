package com.alexburada.TimeTag.registration.controller;

import com.alexburada.TimeTag.registration.dto.*;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import com.alexburada.TimeTag.registration.service.EmployeeRegistrationService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class EmployeeRegistrationController {

    private final EmployeeRegistrationService employeeRegistrationService;

    /**
     * POST /api/v1/employee-registrations
     * Authenticated employee submits a registration request after opening a shared link.
     * Identity (email + name) is taken from the verified Google token; the body only carries the
     * tokenValue (which business to join) and an optional chosen image.
     *
     * @param user    verified employee identity
     * @param request tokenValue, employeeImage
     * @return 201 Created with pending registration details
     */
    @PostMapping("/api/v1/employee-registrations")
    public ResponseEntity<PendingRegistrationResponse> createPendingRegistration(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreatePendingRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(employeeRegistrationService.createPendingRegistration(
                        request, user.email(), user.name()));
    }

    /**
     * GET /api/v1/businesses/{businessId}/pending-employee-registrations
     * Owner retrieves all pending (or filtered) registrations for their business.
     *
     * @param businessId UUID of the business
     * @param user       verified caller identity (must own the business)
     * @param status     optional status filter (PENDING, APPROVED, REJECTED)
     * @return 200 OK with a list of registrations
     */
    @GetMapping("/api/v1/businesses/{businessId}/pending-employee-registrations")
    public ResponseEntity<List<PendingRegistrationResponse>> getPendingRegistrations(
            @PathVariable UUID businessId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) RegistrationStatus status
    ) {
        return ResponseEntity.ok(
                employeeRegistrationService.getPendingRegistrations(businessId, user.email(), status));
    }

    /**
     * PATCH /api/v1/employee-registrations/{id}/approve
     * Owner approves a single pending registration and creates the employee record.
     *
     * @param id   UUID of the pending registration
     * @param user verified caller identity (must own the business)
     * @return 200 OK with the newly created employee record
     */
    @PatchMapping("/api/v1/employee-registrations/{id}/approve")
    public ResponseEntity<EmployeeResponse> approveRegistration(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(employeeRegistrationService.approveRegistration(id, user.email()));
    }

    /**
     * PATCH /api/v1/employee-registrations/{id}/reject
     * Owner rejects a single pending registration.
     *
     * @param id   UUID of the pending registration
     * @param user verified caller identity (must own the business)
     * @return 204 No Content
     */
    @PatchMapping("/api/v1/employee-registrations/{id}/reject")
    public ResponseEntity<Void> rejectRegistration(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        employeeRegistrationService.rejectRegistration(id, user.email());
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /api/v1/employee-registrations/bulk-approve
     * Owner bulk-approves multiple pending registrations at once.
     * Returns a per-item result so the frontend can show successes and failures individually.
     *
     * @param user    verified caller identity (must own the business)
     * @param request businessId, list of registrationIds
     * @return 200 OK with summary and per-item results
     */
    @PatchMapping("/api/v1/employee-registrations/bulk-approve")
    public ResponseEntity<BulkApproveResponse> bulkApprove(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BulkApproveRequest request
    ) {
        return ResponseEntity.ok(employeeRegistrationService.bulkApprove(request, user.email()));
    }

    /**
     * PATCH /api/v1/employee-registrations/bulk-reject
     * Owner bulk-rejects multiple pending registrations at once.
     * Returns a per-item result so the frontend can show successes and failures individually.
     *
     * @param user    verified caller identity (must own the business)
     * @param request businessId, list of registrationIds
     * @return 200 OK with summary and per-item results
     */
    @PatchMapping("/api/v1/employee-registrations/bulk-reject")
    public ResponseEntity<BulkRejectResponse> bulkReject(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody BulkRejectRequest request
    ) {
        return ResponseEntity.ok(employeeRegistrationService.bulkReject(request, user.email()));
    }
}
