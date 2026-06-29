package com.alexburada.TimeTag.offering.service;

import com.alexburada.TimeTag.offering.dto.AssignEmployeeRequest;
import com.alexburada.TimeTag.offering.dto.AssignedEmployeeResponse;
import com.alexburada.TimeTag.offering.dto.BusinessSearchResultResponse;
import com.alexburada.TimeTag.offering.dto.CategoryResponse;
import com.alexburada.TimeTag.offering.dto.ProfessionalResponse;
import com.alexburada.TimeTag.offering.dto.ServiceCreateRequest;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.dto.ServiceUpdateRequest;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;

import java.time.LocalDate;
import java.time.LocalTime;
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

    // ── Client-facing reads (public; no authentication required) ───────────────

    /**
     * Search active services by optional text, category and business city, and optionally by an
     * availability window (date + from/to time). When {@code date} is null or both times are null,
     * no availability filter is applied ("any time").
     */
    List<BusinessSearchResultResponse> searchServices(String query, ServiceCategory category, String location,
                                                      LocalDate date, LocalTime from, LocalTime to);

    /** The selectable service categories (enum value + display label) for the search bar. */
    List<CategoryResponse> getCategories();

    /** Live name suggestions for the search bar: distinct active service names matching a prefix. */
    List<String> suggestServiceNames(String query, ServiceCategory category);

    List<ServiceResponse> getActiveServicesForBusiness(UUID businessId);

    List<ProfessionalResponse> getProfessionalsForService(UUID serviceId);
}
