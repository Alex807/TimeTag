package com.alexburada.TimeTag.business;

import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.business.service.BusinessServiceImpl;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.registration.entity.Employee;
import com.alexburada.TimeTag.registration.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusinessServiceTest {

    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private BusinessMapper businessMapper;
    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private BusinessServiceImpl service;

    private static final String OWNER = "owner@example.com";

    private UUID businessId;
    private Business business;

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
    }

    @Test
    void getBusinessSummary_succeeds() {
        BusinessSummaryResponse summary = new BusinessSummaryResponse(
                businessId, "Acme Salon", null, BusinessCategory.BEAUTY, null);
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.of(business));
        when(businessMapper.toSummary(business)).thenReturn(summary);

        BusinessSummaryResponse result = service.getBusinessSummary(businessId);

        assertThat(result.businessName()).isEqualTo("Acme Salon");
    }

    @Test
    void getBusinessSummary_notFound_throws() {
        // A soft-deleted (or missing) business is invisible to the public summary endpoint.
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBusinessSummary(businessId))
                .isInstanceOf(BusinessNotFoundException.class);
    }

    @Test
    void getBusinessesByOwner_listsActiveOnly() {
        when(businessRepository.findByOwnerEmailAndActiveTrue(OWNER)).thenReturn(List.of(business));

        service.getBusinessesByOwner(OWNER);

        verify(businessRepository).findByOwnerEmailAndActiveTrue(OWNER);
    }

    @Test
    void deleteBusiness_softDeletesAndCascadesToEmployees() {
        Employee e1 = Employee.builder().id(UUID.randomUUID()).businessId(businessId).name("Ana").build();
        Employee e2 = Employee.builder().id(UUID.randomUUID()).businessId(businessId).name("Mihai").build();
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.findByBusinessIdAndActiveTrue(businessId)).thenReturn(List.of(e1, e2));

        service.deleteBusiness(businessId, OWNER);

        // The business and all its employees are soft-deleted; nothing is hard-deleted (history is kept).
        assertThat(business.isActive()).isFalse();
        assertThat(e1.isActive()).isFalse();
        assertThat(e2.isActive()).isFalse();
        verify(employeeRepository).saveAll(List.of(e1, e2));
        verify(businessRepository).save(business);
        verify(businessRepository, never()).delete(any());
    }

    @Test
    void deleteBusiness_wrongOwner_throws() {
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.deleteBusiness(businessId, "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
        assertThat(business.isActive()).isTrue();
        verify(businessRepository, never()).save(any());
        verify(employeeRepository, never()).saveAll(any());
    }

    @Test
    void deleteBusiness_notFound_throws() {
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteBusiness(businessId, OWNER))
                .isInstanceOf(BusinessNotFoundException.class);
    }
}
