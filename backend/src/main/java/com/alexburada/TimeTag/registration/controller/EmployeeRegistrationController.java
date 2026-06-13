package com.alexburada.TimeTag.registration.controller;

import com.alexburada.TimeTag.registration.dto.*;
import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import com.alexburada.TimeTag.registration.service.EmployeeRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class EmployeeRegistrationController {

    private final EmployeeRegistrationService employeeRegistrationService;

    /**
     * POST /api/v1/employee-registrations
     * Public endpoint. Employee submits their name and image after opening a shared link.
     * Creates a pending registration for owner review.
     *
     * @param request tokenValue, employeeName, employeeImage, employeeEmail (optional)
     * @return 201 Created with pending registration details
     */
    @PostMapping("/api/v1/employee-registrations")
    public ResponseEntity<PendingRegistrationResponse> createPendingRegistration(
            @Valid @RequestBody CreatePendingRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(employeeRegistrationService.createPendingRegistration(request));
    }

    /**
     * GET /api/v1/businesses/{businessId}/pending-employee-registrations
     * Protected. Owner retrieves all pending (or filtered) registrations for their business.
     *
     * @param businessId     UUID of the business
     * @param ownerEmail     owner's email for ownership verification
     * @param status         optional status filter (PENDING, APPROVED, REJECTED)
     * @return 200 OK with a list of registrations
     */
    @GetMapping("/api/v1/businesses/{businessId}/pending-employee-registrations")
    public ResponseEntity<List<PendingRegistrationResponse>> getPendingRegistrations(
            @PathVariable UUID businessId,
            @RequestParam String ownerEmail,
            @RequestParam(required = false) RegistrationStatus status
    ) {
        return ResponseEntity.ok(
                employeeRegistrationService.getPendingRegistrations(businessId, ownerEmail, status));
    }

    /**
     * PATCH /api/v1/employee-registrations/{id}/approve
     * Protected. Owner approves a single pending registration and creates the employee record.
     *
     * @param id         UUID of the pending registration
     * @param ownerEmail owner's email for ownership verification
     * @return 200 OK with the newly created employee record
     */
    @PatchMapping("/api/v1/employee-registrations/{id}/approve")
    public ResponseEntity<EmployeeResponse> approveRegistration(
            @PathVariable UUID id,
            @RequestParam String ownerEmail
    ) {
        return ResponseEntity.ok(employeeRegistrationService.approveRegistration(id, ownerEmail));
    }

    /**
     * PATCH /api/v1/employee-registrations/{id}/reject
     * Protected. Owner rejects a single pending registration.
     *
     * @param id         UUID of the pending registration
     * @param ownerEmail owner's email for ownership verification
     * @return 204 No Content
     */
    @PatchMapping("/api/v1/employee-registrations/{id}/reject")
    public ResponseEntity<Void> rejectRegistration(
            @PathVariable UUID id,
            @RequestParam String ownerEmail
    ) {
        employeeRegistrationService.rejectRegistration(id, ownerEmail);
        return ResponseEntity.noContent().build();
    }

    /**
     * PATCH /api/v1/employee-registrations/bulk-approve
     * Protected. Owner bulk-approves multiple pending registrations at once.
     * Returns a per-item result so the frontend can show successes and failures individually.
     *
     * @param request businessId, ownerEmail, list of registrationIds
     * @return 200 OK with summary and per-item results
     */
    @PatchMapping("/api/v1/employee-registrations/bulk-approve")
    public ResponseEntity<BulkApproveResponse> bulkApprove(
            @Valid @RequestBody BulkApproveRequest request
    ) {
        return ResponseEntity.ok(employeeRegistrationService.bulkApprove(request));
    }

    /**
     * PATCH /api/v1/employee-registrations/bulk-reject
     * Protected. Owner bulk-rejects multiple pending registrations at once.
     * Returns a per-item result so the frontend can show successes and failures individually.
     *
     * @param request businessId, ownerEmail, list of registrationIds
     * @return 200 OK with summary and per-item results
     */
    @PatchMapping("/api/v1/employee-registrations/bulk-reject")
    public ResponseEntity<BulkRejectResponse> bulkReject(
            @Valid @RequestBody BulkRejectRequest request
    ) {
        return ResponseEntity.ok(employeeRegistrationService.bulkReject(request));
    }
}

