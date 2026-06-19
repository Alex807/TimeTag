package com.alexburada.TimeTag.registration.controller;

import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.service.EmployeeDirectoryService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
}
