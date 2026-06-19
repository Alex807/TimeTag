package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.registration.dto.EmployeeResponse;

import java.util.List;
import java.util.UUID;

/**
 * Read-only listing of the employees that belong to a business. Distinct from
 * {@link EmployeeRegistrationService}, which handles the onboarding (token/pending/approve) flow.
 */
public interface EmployeeDirectoryService {

    List<EmployeeResponse> getEmployeesByBusiness(UUID businessId, String ownerEmail);
}
