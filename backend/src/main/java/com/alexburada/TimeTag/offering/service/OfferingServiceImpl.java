package com.alexburada.TimeTag.offering.service;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.EmployeeNotFoundException;
import com.alexburada.TimeTag.exception.EmployeeServiceMismatchException;
import com.alexburada.TimeTag.exception.ServiceNotFoundException;
import com.alexburada.TimeTag.location.service.LocationService;
import com.alexburada.TimeTag.offering.dto.AssignEmployeeRequest;
import com.alexburada.TimeTag.offering.dto.AssignedEmployeeResponse;
import com.alexburada.TimeTag.offering.dto.BusinessSearchResultResponse;
import com.alexburada.TimeTag.offering.dto.CategoryResponse;
import com.alexburada.TimeTag.offering.dto.ProfessionalResponse;
import com.alexburada.TimeTag.offering.dto.ServiceCreateRequest;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.dto.ServiceSearchResponse;
import com.alexburada.TimeTag.offering.dto.ServiceUpdateRequest;
import com.alexburada.TimeTag.offering.entity.EmployeeService;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import com.alexburada.TimeTag.offering.mapper.ServiceMapper;
import com.alexburada.TimeTag.offering.repository.EmployeeServiceRepository;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

// The @Service stereotype is fully qualified here to avoid a name clash with the
// offering "Service" entity that this class works with.
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class OfferingServiceImpl implements OfferingService {

    /** Cap on the live service-name suggestions returned to the search bar. */
    private static final int SUGGESTION_LIMIT = 10;

    private final ServiceRepository serviceRepository;
    private final BusinessRepository businessRepository;
    private final ServiceMapper serviceMapper;
    private final EmployeeServiceRepository employeeServiceRepository;
    private final EmployeeRepository employeeRepository;
    private final BusinessMapper businessMapper;
    private final LocationService locationService;

    @Override
    public ServiceResponse createService(ServiceCreateRequest request, String ownerEmail) {
        Business business = loadOwnedBusiness(request.businessId(), ownerEmail);

        Service service = serviceMapper.toEntity(request, business);
        Service saved = serviceRepository.save(service);
        return serviceMapper.toResponse(saved);
    }

    @Override
    public List<ServiceResponse> getServicesByBusiness(UUID businessId, String ownerEmail) {
        loadOwnedBusiness(businessId, ownerEmail);

        return serviceRepository.findByBusiness_IdAndActiveTrue(businessId)
                .stream()
                .map(serviceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ServiceResponse updateService(UUID serviceId, String ownerEmail, ServiceUpdateRequest request) {
        Service service = loadOwnedService(serviceId, ownerEmail);

        serviceMapper.applyUpdate(request, service);
        Service saved = serviceRepository.save(service);
        return serviceMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteService(UUID serviceId, String ownerEmail) {
        Service service = loadOwnedService(serviceId, ownerEmail);

        service.setActive(false);
        serviceRepository.save(service);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignedEmployeeResponse> getEmployeesForService(UUID serviceId, String ownerEmail) {
        Service service = loadOwnedService(serviceId, ownerEmail);

        return employeeServiceRepository.findWithEmployeeByServiceId(service.getId())
                .stream()
                .map(link -> {
                    Employee employee = link.getEmployee();
                    return new AssignedEmployeeResponse(employee.getId(), employee.getName(), employee.getImageUrl());
                })
                .toList();
    }

    @Override
    @Transactional
    public AssignedEmployeeResponse assignEmployee(UUID serviceId, String ownerEmail, AssignEmployeeRequest request) {
        Service service = loadOwnedService(serviceId, ownerEmail);

        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new EmployeeNotFoundException(
                        "Employee with id '" + request.employeeId() + "' not found."));

        // The employee must work for the same business that owns the service.
        if (!employee.getBusinessId().equals(service.getBusiness().getId())) {
            throw new EmployeeServiceMismatchException(
                    "This employee does not belong to the same business as the service.");
        }

        // Idempotent: assigning an already-assigned employee just returns the existing link.
        if (!employeeServiceRepository.existsByEmployee_IdAndService_Id(employee.getId(), service.getId())) {
            EmployeeService link = EmployeeService.builder()
                    .employee(employee)
                    .service(service)
                    .build();
            employeeServiceRepository.save(link);
        }

        return new AssignedEmployeeResponse(employee.getId(), employee.getName(), employee.getImageUrl());
    }

    @Override
    @Transactional
    public void unassignEmployee(UUID serviceId, UUID employeeId, String ownerEmail) {
        Service service = loadOwnedService(serviceId, ownerEmail);

        // Idempotent: deletes the link if present, no-op otherwise.
        employeeServiceRepository.deleteByEmployee_IdAndService_Id(employeeId, service.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceSearchResponse searchServices(String query, ServiceCategory category, String location,
                                                LocalDate date, LocalTime from, LocalTime to) {
        String q = blankToNull(query);
        String city = blankToNull(location);
        // Free text matches loosely: besides the service name, it also matches by category, so typing
        // e.g. "massage" surfaces MASSAGE services even when the owner named one "Masaj suedez".
        List<ServiceCategory> qCats = matchingCategories(q);

        // First, the exact-city search.
        List<Service> matches = runSearch(q, category, qCats, city, null, date, from, to);
        String widenedCounty = null;

        // If the chosen city has no businesses, widen to its county: re-run filtering by the business
        // district (= county) instead of the city, and tell the caller we broadened so it can explain.
        if (matches.isEmpty() && city != null) {
            String county = locationService.countyOf(city).orElse(null);
            if (county != null) {
                List<Service> widened = runSearch(q, category, qCats, null, county, date, from, to);
                if (!widened.isEmpty()) {
                    matches = widened;
                    widenedCounty = county;
                }
            }
        }

        return new ServiceSearchResponse(toResults(matches), widenedCounty);
    }

    /**
     * Runs the search filtering by either a city or a district (county) — the other stays null. The
     * working-hours availability filter is applied only when a concrete date + time window is given
     * ("any time" otherwise).
     */
    private List<Service> runSearch(String q, ServiceCategory category, List<ServiceCategory> qCats,
                                    String city, String district, LocalDate date, LocalTime from, LocalTime to) {
        if (date == null || (from == null && to == null)) {
            return serviceRepository.searchActiveServices(q, category, qCats, city, district);
        }
        DayOfWeek dow = date.getDayOfWeek();
        LocalTime windowStart = (from != null) ? from : LocalTime.MIN;
        LocalTime windowEnd = (to != null) ? to : LocalTime.MAX;
        return serviceRepository.searchActiveServicesAvailable(q, category, qCats, city, district, dow, windowStart, windowEnd);
    }

    /** Groups the matching services by their business (the query is ordered by business name). */
    private List<BusinessSearchResultResponse> toResults(List<Service> matches) {
        Map<UUID, List<Service>> byBusiness = matches.stream()
                .collect(Collectors.groupingBy(
                        service -> service.getBusiness().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        return byBusiness.values().stream()
                .map(group -> new BusinessSearchResultResponse(
                        businessMapper.toSummary(group.get(0).getBusiness()),
                        group.stream().map(serviceMapper::toResponse).toList()))
                .toList();
    }

    @Override
    public List<CategoryResponse> getCategories() {
        return Arrays.stream(ServiceCategory.values())
                .map(c -> new CategoryResponse(c.name(), c.label()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> suggestServiceNames(String query, ServiceCategory category) {
        return serviceRepository.suggestServiceNames(blankToNull(query), category).stream()
                .limit(SUGGESTION_LIMIT)
                .toList();
    }

    @Override
    public List<ServiceResponse> getActiveServicesForBusiness(UUID businessId) {
        // Reject a soft-deleted (or missing) business so its booking pages can't be reached by deep link.
        businessRepository.findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + businessId + "' not found."));
        return serviceRepository.findByBusiness_IdAndActiveTrue(businessId)
                .stream()
                .map(serviceMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfessionalResponse> getProfessionalsForService(UUID serviceId) {
        return employeeServiceRepository.findWithEmployeeByServiceId(serviceId)
                .stream()
                .map(link -> {
                    Employee employee = link.getEmployee();
                    return new ProfessionalResponse(
                            employee.getId(), employee.getName(), employee.getImageUrl(), employee.getDescription());
                })
                .toList();
    }

    /** Trims a query param, treating blank/empty as "not provided" (null) so JPQL skips the filter. */
    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    /**
     * Service categories whose enum name or display label contains the free-text query
     * (case-insensitive). This lets a typed term match by category as well as by service name —
     * e.g. "massage" surfaces every MASSAGE service even when the owner named it "Masaj suedez".
     * Empty for a null/too-short (< 2 chars) query, where a contains-match would be too broad; the
     * empty list binds to the {@code in :qCats} clause as a no-op.
     */
    private static List<ServiceCategory> matchingCategories(String q) {
        if (q == null || q.length() < 2) {
            return List.of();
        }
        String needle = q.toLowerCase();
        return Arrays.stream(ServiceCategory.values())
                .filter(c -> c.name().toLowerCase().contains(needle) || c.label().toLowerCase().contains(needle))
                .toList();
    }

    /**
     * Loads a business and verifies the caller owns it, mirroring the ownership checks in
     * BusinessServiceImpl. Throws 404 if missing, 403 if the caller is not the owner.
     */
    private Business loadOwnedBusiness(UUID businessId, String ownerEmail) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + businessId + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to manage services for this business.");
        }
        return business;
    }

    /**
     * Loads an active service and verifies the caller owns the business it belongs to.
     * Reading {@code service.getBusiness().getOwnerEmail()} initialises the lazy business,
     * so the update/delete callers are @Transactional to keep the session open.
     */
    private Service loadOwnedService(UUID serviceId, String ownerEmail) {
        Service service = serviceRepository.findByIdAndActiveTrue(serviceId)
                .orElseThrow(() -> new ServiceNotFoundException(
                        "Service with id '" + serviceId + "' not found."));

        if (!service.getBusiness().getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException(
                    "You do not have permission to manage this service.");
        }
        return service;
    }
}
