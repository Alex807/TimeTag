package com.alexburada.TimeTag.offering.service;

import com.alexburada.TimeTag.offering.dto.AssignEmployeeRequest;
import com.alexburada.TimeTag.offering.dto.AssignedEmployeeResponse;
import com.alexburada.TimeTag.offering.dto.BusinessSearchResultResponse;
import com.alexburada.TimeTag.offering.dto.ProfessionalResponse;
import com.alexburada.TimeTag.offering.dto.ServiceCreateRequest;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.dto.ServiceUpdateRequest;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;

import java.util.List;
import java.util.UUID;

public interface OfferingService {

    ServiceResponse createService(ServiceCreateRequest request, String ownerEmail);

    List<ServiceResponse> getServicesByBusiness(UUID businessId, String ownerEmail);

    ServiceResponse updateService(UUID serviceId, String ownerEmail, ServiceUpdateRequest request);

    void deleteService(UUID serviceId, String ownerEmail);

    // ── Staff assignment ──────────────────────────────────────────────────────

    List<AssignedEmployeeResponse> getEmployeesForService(UUID serviceId, String ownerEmail);

    AssignedEmployeeResponse assignEmployee(UUID serviceId, String ownerEmail, AssignEmployeeRequest request);

    void unassignEmployee(UUID serviceId, UUID employeeId, String ownerEmail);

    // ── Client-facing reads (no ownership; any authenticated user) ─────────────

    List<BusinessSearchResultResponse> searchServices(String query, ServiceCategory category);

    List<ServiceResponse> getActiveServicesForBusiness(UUID businessId);

    List<ProfessionalResponse> getProfessionalsForService(UUID serviceId);
}
