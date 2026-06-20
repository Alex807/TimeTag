package com.alexburada.TimeTag.offering.controller;

import com.alexburada.TimeTag.offering.dto.AssignEmployeeRequest;
import com.alexburada.TimeTag.offering.dto.AssignedEmployeeResponse;
import com.alexburada.TimeTag.offering.dto.ServiceCreateRequest;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.dto.ServiceUpdateRequest;
import com.alexburada.TimeTag.offering.service.OfferingService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/services")
@AllArgsConstructor
public class ServiceController {

    private OfferingService offeringService;

    /**
     * POST /api/v1/services
     * Create a new service for a business the caller owns.
     */
    @PostMapping
    public ResponseEntity<ServiceResponse> createService(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ServiceCreateRequest request
    ) {
        ServiceResponse response = offeringService.createService(request, user.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/v1/services?businessId={id}
     * List the active services of a business the caller owns.
     */
    @GetMapping
    public ResponseEntity<List<ServiceResponse>> getServicesByBusiness(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam UUID businessId
    ) {
        List<ServiceResponse> services = offeringService.getServicesByBusiness(businessId, user.email());
        return ResponseEntity.ok(services);
    }

    /**
     * PUT /api/v1/services/{id}
     * Update a service. Only the owner of its business can update it.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ServiceResponse> updateService(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ServiceUpdateRequest request
    ) {
        ServiceResponse response = offeringService.updateService(id, user.email(), request);
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/v1/services/{id}
     * Soft-delete a service (sets active = false). Only the owner of its business can delete it.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        offeringService.deleteService(id, user.email());
        return ResponseEntity.noContent().build();
    }

    // ── Staff assignment (which employees can perform a service) ───────────────

    /**
     * GET /api/v1/services/{serviceId}/employees
     * List the employees assigned to a service.
     */
    @GetMapping("/{serviceId}/employees")
    public ResponseEntity<List<AssignedEmployeeResponse>> getServiceEmployees(
            @PathVariable UUID serviceId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(offeringService.getEmployeesForService(serviceId, user.email()));
    }

    /**
     * POST /api/v1/services/{serviceId}/employees
     * Assign an employee to a service. Idempotent — assigning twice is a no-op.
     */
    @PostMapping("/{serviceId}/employees")
    public ResponseEntity<AssignedEmployeeResponse> assignEmployee(
            @PathVariable UUID serviceId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AssignEmployeeRequest request
    ) {
        AssignedEmployeeResponse response = offeringService.assignEmployee(serviceId, user.email(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * DELETE /api/v1/services/{serviceId}/employees/{employeeId}
     * Unassign an employee from a service.
     */
    @DeleteMapping("/{serviceId}/employees/{employeeId}")
    public ResponseEntity<Void> unassignEmployee(
            @PathVariable UUID serviceId,
            @PathVariable UUID employeeId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        offeringService.unassignEmployee(serviceId, employeeId, user.email());
        return ResponseEntity.noContent().build();
    }
}
