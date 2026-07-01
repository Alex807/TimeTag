package com.alexburada.TimeTag.registration;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.registration.dto.EmployeeResponse;
import com.alexburada.TimeTag.registration.dto.UpdateEmployeeRequest;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.mapper.RegistrationMapper;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import com.alexburada.TimeTag.registration.service.EmployeeDirectoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeDirectoryServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private RegistrationMapper registrationMapper;

    @InjectMocks
    private EmployeeDirectoryServiceImpl service;

    private static final String OWNER = "owner@example.com";

    private UUID businessId;
    private Business business;
    private Employee employee;

    @BeforeEach
    void setUp() {
        businessId = UUID.randomUUID();
        business = Business.builder()
                .id(businessId)
                .ownerEmail(OWNER)
                .businessName("Acme Salon")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.BEAUTY)
                .build();
        employee = Employee.builder()
                .id(UUID.randomUUID())
                .businessId(businessId)
                .name("Ana Pop")
                .imageUrl("https://img/ana.png")
                .email("ana@acme.com")
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void getEmployeesByBusiness_succeeds() {
        EmployeeResponse mapped = new EmployeeResponse(
                employee.getId(), businessId, "Ana Pop", "https://img/ana.png", "ana@acme.com", "Stylist", employee.getCreatedAt());

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.findByBusinessIdAndActiveTrue(businessId)).thenReturn(List.of(employee));
        when(registrationMapper.toEmployeeResponse(employee)).thenReturn(mapped);

        List<EmployeeResponse> result = service.getEmployeesByBusiness(businessId, OWNER);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Ana Pop");
    }

    @Test
    void updateEmployee_succeeds() {
        UpdateEmployeeRequest req = new UpdateEmployeeRequest("Nails Artist");
        EmployeeResponse mapped = new EmployeeResponse(
                employee.getId(), businessId, "Ana Pop", "https://img/ana.png", "ana@acme.com", "Nails Artist", employee.getCreatedAt());

        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.save(employee)).thenReturn(employee);
        when(registrationMapper.toEmployeeResponse(employee)).thenReturn(mapped);

        EmployeeResponse result = service.updateEmployee(employee.getId(), OWNER, req);

        assertThat(employee.getDescription()).isEqualTo("Nails Artist");
        assertThat(result.description()).isEqualTo("Nails Artist");
    }

    @Test
    void updateEmployee_wrongOwner_throws() {
        UpdateEmployeeRequest req = new UpdateEmployeeRequest("Nails Artist");

        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.updateEmployee(employee.getId(), "hacker@evil.com", req))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void getEmployeesByBusiness_businessNotFound_throws() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getEmployeesByBusiness(businessId, OWNER))
                .isInstanceOf(BusinessNotFoundException.class);
    }

    @Test
    void getEmployeesByBusiness_wrongOwner_throws() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.getEmployeesByBusiness(businessId, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    @Test
    void deactivateEmployee_succeeds() {
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.save(employee)).thenReturn(employee);

        service.deactivateEmployee(employee.getId(), OWNER);

        assertThat(employee.isActive()).isFalse();
        verify(employeeRepository).save(employee);
    }

    @Test
    void deactivateEmployee_wrongOwner_throws() {
        when(employeeRepository.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.deactivateEmployee(employee.getId(), "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(employeeRepository, never()).save(any());
    }
}
