package com.alexburada.TimeTag.registration.controller;

import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.dto.UpdateEmployeeRequest;
import com.alexburada.TimeTag.registration.service.EmployeeDirectoryService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeDirectoryService employeeDirectoryService;

    /**
     * GET /api/v1/businesses/{businessId}/employees
     * List the employees of a business. Only the business owner may call it.
     */
    @GetMapping("/api/v1/businesses/{businessId}/employees")
    public ResponseEntity<List<EmployeeResponse>> getEmployees(
            @PathVariable UUID businessId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(employeeDirectoryService.getEmployeesByBusiness(businessId, user.email()));
    }

    /**
     * PATCH /api/v1/employees/{employeeId}
     * Update an employee's editable profile fields (currently the description). Owner-only.
     */
    @PatchMapping("/api/v1/employees/{employeeId}")
    public ResponseEntity<EmployeeResponse> updateEmployee(
            @PathVariable UUID employeeId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateEmployeeRequest request
    ) {
        return ResponseEntity.ok(employeeDirectoryService.updateEmployee(employeeId, user.email(), request));
    }

    /**
     * DELETE /api/v1/employees/{employeeId}
     * Soft-remove an employee from the business. Owner-only. Their past appointments are preserved.
     */
    @DeleteMapping("/api/v1/employees/{employeeId}")
    public ResponseEntity<Void> removeEmployee(
            @PathVariable UUID employeeId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        employeeDirectoryService.deactivateEmployee(employeeId, user.email());
        return ResponseEntity.noContent().build();
    }
}
