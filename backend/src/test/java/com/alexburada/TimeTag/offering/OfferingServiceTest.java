package com.alexburada.TimeTag.offering;

import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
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
import com.alexburada.TimeTag.offering.service.OfferingServiceImpl;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfferingServiceTest {

    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private ServiceMapper serviceMapper;
    @Mock
    private EmployeeServiceRepository employeeServiceRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private BusinessMapper businessMapper;
    @Mock
    private LocationService locationService;

    @InjectMocks
    private OfferingServiceImpl offeringService;

    private static final String OWNER = "owner@example.com";

    private UUID businessId;
    private UUID serviceId;
    private UUID employeeId;
    private Business business;
    private Service service;
    private Employee employee;

    @BeforeEach
    void setUp() {
        businessId = UUID.randomUUID();
        serviceId = UUID.randomUUID();

        business = Business.builder()
                .id(businessId)
                .ownerEmail(OWNER)
                .businessName("Acme Salon")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.BEAUTY)
                .build();

        service = Service.builder()
                .id(serviceId)
                .business(business)
                .name("Haircut")
                .description("Men's haircut")
                .price(new BigDecimal("50.00"))
                .durationMinutes(30)
                .category(ServiceCategory.HAIR)
                .active(true)
                .createdAt(Instant.now())
                .build();

        employeeId = UUID.randomUUID();
        employee = Employee.builder()
                .id(employeeId)
                .businessId(businessId)
                .name("Ana Pop")
                .imageUrl("https://img/ana.png")
                .email("ana@acme.com")
                .build();
    }

    @Test
    void createService_succeeds() {
        ServiceCreateRequest request = new ServiceCreateRequest(
                businessId, "Haircut", "Men's haircut", new BigDecimal("50.00"), 30, ServiceCategory.HAIR);
        ServiceResponse expected = new ServiceResponse(
                serviceId, businessId, "Haircut", "Men's haircut", new BigDecimal("50.00"),
                30, ServiceCategory.HAIR, true, service.getCreatedAt());

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(serviceMapper.toEntity(request, business)).thenReturn(service);
        when(serviceRepository.save(service)).thenReturn(service);
        when(serviceMapper.toResponse(service)).thenReturn(expected);

        ServiceResponse response = offeringService.createService(request, OWNER);

        assertThat(response).isNotNull();
        assertThat(response.name()).isEqualTo("Haircut");
        assertThat(response.businessId()).isEqualTo(businessId);
        assertThat(response.active()).isTrue();
        verify(serviceRepository).save(service);
    }

    @Test
    void createService_businessNotFound_throws() {
        ServiceCreateRequest request = new ServiceCreateRequest(
                businessId, "Haircut", null, new BigDecimal("50.00"), 30, ServiceCategory.HAIR);

        when(businessRepository.findById(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offeringService.createService(request, OWNER))
                .isInstanceOf(BusinessNotFoundException.class);
        verify(serviceRepository, never()).save(any());
    }

    @Test
    void createService_wrongOwner_throws() {
        ServiceCreateRequest request = new ServiceCreateRequest(
                businessId, "Haircut", null, new BigDecimal("50.00"), 30, ServiceCategory.HAIR);

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> offeringService.createService(request, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(serviceRepository, never()).save(any());
    }

    @Test
    void getServicesByBusiness_returnsActiveServices() {
        ServiceResponse expected = new ServiceResponse(
                serviceId, businessId, "Haircut", "Men's haircut", new BigDecimal("50.00"),
                30, ServiceCategory.HAIR, true, service.getCreatedAt());

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(serviceRepository.findByBusiness_IdAndActiveTrue(businessId)).thenReturn(List.of(service));
        when(serviceMapper.toResponse(service)).thenReturn(expected);

        List<ServiceResponse> result = offeringService.getServicesByBusiness(businessId, OWNER);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Haircut");
    }

    @Test
    void updateService_succeeds() {
        ServiceUpdateRequest request = new ServiceUpdateRequest(
                "Haircut & Beard", "Updated", new BigDecimal("70.00"), 45, ServiceCategory.HAIR);
        ServiceResponse expected = new ServiceResponse(
                serviceId, businessId, "Haircut & Beard", "Updated", new BigDecimal("70.00"),
                45, ServiceCategory.HAIR, true, service.getCreatedAt());

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(serviceRepository.save(service)).thenReturn(service);
        when(serviceMapper.toResponse(service)).thenReturn(expected);

        ServiceResponse response = offeringService.updateService(serviceId, OWNER, request);

        assertThat(response.name()).isEqualTo("Haircut & Beard");
        verify(serviceMapper).applyUpdate(request, service);
        verify(serviceRepository).save(service);
    }

    @Test
    void updateService_serviceNotFound_throws() {
        ServiceUpdateRequest request = new ServiceUpdateRequest(
                "Haircut", null, new BigDecimal("50.00"), 30, ServiceCategory.HAIR);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offeringService.updateService(serviceId, OWNER, request))
                .isInstanceOf(ServiceNotFoundException.class);
    }

    @Test
    void updateService_wrongOwner_throws() {
        ServiceUpdateRequest request = new ServiceUpdateRequest(
                "Haircut", null, new BigDecimal("50.00"), 30, ServiceCategory.HAIR);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));

        assertThatThrownBy(() -> offeringService.updateService(serviceId, "hacker@evil.com", request))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(serviceRepository, never()).save(any());
    }

    @Test
    void deleteService_softDeletes() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(serviceRepository.save(service)).thenReturn(service);

        offeringService.deleteService(serviceId, OWNER);

        assertThat(service.isActive()).isFalse();
        verify(serviceRepository).save(service);
    }

    @Test
    void deleteService_wrongOwner_throws() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));

        assertThatThrownBy(() -> offeringService.deleteService(serviceId, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
        assertThat(service.isActive()).isTrue();
        verify(serviceRepository, never()).save(any());
    }

    // ── Staff assignment ──────────────────────────────────────────────────────

    @Test
    void assignEmployee_succeeds() {
        AssignEmployeeRequest request = new AssignEmployeeRequest(employeeId);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(employeeServiceRepository.existsByEmployee_IdAndService_Id(employeeId, serviceId)).thenReturn(false);

        AssignedEmployeeResponse response = offeringService.assignEmployee(serviceId, OWNER, request);

        assertThat(response.employeeId()).isEqualTo(employeeId);
        assertThat(response.name()).isEqualTo("Ana Pop");
        verify(employeeServiceRepository).save(any(EmployeeService.class));
    }

    @Test
    void assignEmployee_alreadyAssigned_isIdempotent() {
        AssignEmployeeRequest request = new AssignEmployeeRequest(employeeId);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(employeeServiceRepository.existsByEmployee_IdAndService_Id(employeeId, serviceId)).thenReturn(true);

        AssignedEmployeeResponse response = offeringService.assignEmployee(serviceId, OWNER, request);

        assertThat(response.employeeId()).isEqualTo(employeeId);
        verify(employeeServiceRepository, never()).save(any());
    }

    @Test
    void assignEmployee_businessMismatch_throws() {
        Employee otherBusinessEmployee = Employee.builder()
                .id(employeeId)
                .businessId(UUID.randomUUID())
                .name("Other")
                .build();
        AssignEmployeeRequest request = new AssignEmployeeRequest(employeeId);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.of(otherBusinessEmployee));

        assertThatThrownBy(() -> offeringService.assignEmployee(serviceId, OWNER, request))
                .isInstanceOf(EmployeeServiceMismatchException.class);
        verify(employeeServiceRepository, never()).save(any());
    }

    @Test
    void assignEmployee_employeeNotFound_throws() {
        AssignEmployeeRequest request = new AssignEmployeeRequest(employeeId);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeRepository.findById(employeeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> offeringService.assignEmployee(serviceId, OWNER, request))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    void assignEmployee_wrongOwner_throws() {
        AssignEmployeeRequest request = new AssignEmployeeRequest(employeeId);

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));

        assertThatThrownBy(() -> offeringService.assignEmployee(serviceId, "hacker@evil.com", request))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(employeeRepository, never()).findById(any());
    }

    @Test
    void unassignEmployee_succeeds() {
        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));

        offeringService.unassignEmployee(serviceId, employeeId, OWNER);

        verify(employeeServiceRepository).deleteByEmployee_IdAndService_Id(employeeId, serviceId);
    }

    @Test
    void getEmployeesForService_returnsAssigned() {
        EmployeeService link = EmployeeService.builder()
                .id(UUID.randomUUID())
                .employee(employee)
                .service(service)
                .build();

        when(serviceRepository.findByIdAndActiveTrue(serviceId)).thenReturn(Optional.of(service));
        when(employeeServiceRepository.findWithEmployeeByServiceId(serviceId)).thenReturn(List.of(link));

        List<AssignedEmployeeResponse> result = offeringService.getEmployeesForService(serviceId, OWNER);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).employeeId()).isEqualTo(employeeId);
        assertThat(result.get(0).name()).isEqualTo("Ana Pop");
    }

    // ── Client-facing reads ───────────────────────────────────────────────────

    @Test
    void searchServices_anyTime_groupsByBusinessUsingPlainQuery() {
        BusinessSummaryResponse summary = new BusinessSummaryResponse(
                businessId, "Acme Salon", null, List.of(), BusinessCategory.BEAUTY, null, null, null, "0700000000");
        ServiceResponse serviceResponse = new ServiceResponse(
                serviceId, businessId, "Haircut", "Men's haircut", new BigDecimal("50.00"),
                30, ServiceCategory.HAIR, true, service.getCreatedAt());

        when(serviceRepository.searchActiveServices(any(), any(), any(), any(), any())).thenReturn(List.of(service));
        when(businessMapper.toSummary(business)).thenReturn(summary);
        when(serviceMapper.toResponse(service)).thenReturn(serviceResponse);

        // No date / no window -> the "any time" path.
        ServiceSearchResponse result =
                offeringService.searchServices("hair", null, null, null, null, null);

        assertThat(result.results()).hasSize(1);
        assertThat(result.results().get(0).business().businessName()).isEqualTo("Acme Salon");
        assertThat(result.results().get(0).matchingServices()).hasSize(1);
        assertThat(result.widenedCounty()).isNull();
        // "hair" matches the HAIR category by name, so it is forwarded as qCats with the raw term.
        verify(serviceRepository).searchActiveServices("hair", null, List.of(ServiceCategory.HAIR), null, null);
        verify(serviceRepository, never())
                .searchActiveServicesAvailable(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void searchServices_withTimeWindow_usesAvailabilityQueryWithDerivedDayAndWindow() {
        BusinessSummaryResponse summary = new BusinessSummaryResponse(
                businessId, "Acme Salon", null, List.of(), BusinessCategory.BEAUTY, null, null, null, "0700000000");
        ServiceResponse serviceResponse = new ServiceResponse(
                serviceId, businessId, "Haircut", "Men's haircut", new BigDecimal("50.00"),
                30, ServiceCategory.HAIR, true, service.getCreatedAt());
        LocalDate monday = LocalDate.of(2026, 6, 22); // a Monday

        when(serviceRepository.searchActiveServicesAvailable(
                any(), any(), any(), any(), any(), eq(DayOfWeek.MONDAY), eq(LocalTime.of(9, 0)), eq(LocalTime.of(12, 0))))
                .thenReturn(List.of(service));
        when(businessMapper.toSummary(business)).thenReturn(summary);
        when(serviceMapper.toResponse(service)).thenReturn(serviceResponse);

        ServiceSearchResponse result = offeringService.searchServices(
                "hair", null, "Cluj-Napoca", monday, LocalTime.of(9, 0), LocalTime.of(12, 0));

        assertThat(result.results()).hasSize(1);
        verify(serviceRepository).searchActiveServicesAvailable(
                "hair", null, List.of(ServiceCategory.HAIR), "Cluj-Napoca", null, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0));
        verify(serviceRepository, never()).searchActiveServices(any(), any(), any(), any(), any());
    }

    @Test
    void searchServices_freeText_passesCategoriesMatchedByLabel() {
        when(serviceRepository.searchActiveServices(any(), any(), any(), any(), any())).thenReturn(List.of());

        // "massage" matches no service NAME in this stub, but it matches the MASSAGE category and must
        // be forwarded as qCats so the query can still find massage services by category.
        offeringService.searchServices("massage", null, null, null, null, null);

        verify(serviceRepository).searchActiveServices("massage", null, List.of(ServiceCategory.MASSAGE), null, null);
    }

    @Test
    void getCategories_returnsAllEnumValuesWithLabels() {
        List<CategoryResponse> categories = offeringService.getCategories();

        assertThat(categories).hasSize(ServiceCategory.values().length);
        assertThat(categories).contains(new CategoryResponse("HOME_SERVICES", "Home services"));
        assertThat(categories).contains(new CategoryResponse("HAIR", "Hair"));
    }

    @Test
    void suggestServiceNames_delegatesAndTrimsBlankToNull() {
        when(serviceRepository.suggestServiceNames(null, ServiceCategory.HAIR))
                .thenReturn(List.of("Haircut", "Hair colour"));

        List<String> result = offeringService.suggestServiceNames("   ", ServiceCategory.HAIR);

        assertThat(result).containsExactly("Haircut", "Hair colour");
        verify(serviceRepository).suggestServiceNames(null, ServiceCategory.HAIR);
    }

    @Test
    void getActiveServicesForBusiness_returnsActive() {
        ServiceResponse serviceResponse = new ServiceResponse(
                serviceId, businessId, "Haircut", "Men's haircut", new BigDecimal("50.00"),
                30, ServiceCategory.HAIR, true, service.getCreatedAt());

        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.of(business));
        when(serviceRepository.findByBusiness_IdAndActiveTrue(businessId)).thenReturn(List.of(service));
        when(serviceMapper.toResponse(service)).thenReturn(serviceResponse);

        List<ServiceResponse> result = offeringService.getActiveServicesForBusiness(businessId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Haircut");
    }

    @Test
    void getProfessionalsForService_returnsQualified() {
        EmployeeService link = EmployeeService.builder()
                .id(UUID.randomUUID()).employee(employee).service(service).build();

        when(employeeServiceRepository.findWithEmployeeByServiceId(serviceId)).thenReturn(List.of(link));

        List<ProfessionalResponse> result = offeringService.getProfessionalsForService(serviceId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).employeeId()).isEqualTo(employeeId);
        assertThat(result.get(0).name()).isEqualTo("Ana Pop");
    }
}
