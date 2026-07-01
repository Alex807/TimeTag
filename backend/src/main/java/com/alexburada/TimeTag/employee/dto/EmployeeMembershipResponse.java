package com.alexburada.TimeTag.employee.dto;

import java.util.UUID;

/**
 * One business an employee belongs to, shown in the employee dashboard's business switcher and header.
 * A person may have several (one per business they work at); the dashboard scopes everything to the
 * selected one.
 */
public record EmployeeMembershipResponse(
        UUID employeeId,
        UUID businessId,
        String businessName,
        String name,
        String imageUrl,
        String description
) {}
