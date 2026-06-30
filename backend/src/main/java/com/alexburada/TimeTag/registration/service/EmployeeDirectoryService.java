package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.dto.UpdateEmployeeRequest;

import java.util.List;
import java.util.UUID;

/**
 * Listing and light editing of the employees that belong to a business. Distinct from
 * {@link EmployeeRegistrationService}, which handles the onboarding (token/pending/approve) flow.
 */
public interface EmployeeDirectoryService {

    List<EmployeeResponse> getEmployeesByBusiness(UUID businessId, String ownerEmail);

    EmployeeResponse updateEmployee(UUID employeeId, String ownerEmail, UpdateEmployeeRequest request);

    /** Soft-removes an employee from the business (owner-only). Their appointment history is kept. */
    void deactivateEmployee(UUID employeeId, String ownerEmail);
}
