package com.alexburada.TimeTag.business;

import com.alexburada.TimeTag.business.dto.AddressDto;
import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.business.service.BusinessServiceImpl;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.geocoding.GeoLocation;
import com.alexburada.TimeTag.geocoding.GeocodingService;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.repository.ServiceRepository;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusinessServiceTest {

    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private BusinessMapper businessMapper;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private ServiceRepository serviceRepository;
    @Mock
    private GeocodingService geocodingService;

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
                businessId, "Acme Salon", null, List.of(), BusinessCategory.BEAUTY, null, null, null, "0700000000");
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
    void deleteBusiness_softDeletesAndCascadesToEmployeesAndServices() {
        Employee e1 = Employee.builder().id(UUID.randomUUID()).businessId(businessId).name("Ana").build();
        Employee e2 = Employee.builder().id(UUID.randomUUID()).businessId(businessId).name("Mihai").build();
        Service s1 = Service.builder().id(UUID.randomUUID()).name("Haircut").active(true).build();
        Service s2 = Service.builder().id(UUID.randomUUID()).name("Shave").active(true).build();
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.of(business));
        when(employeeRepository.findByBusinessIdAndActiveTrue(businessId)).thenReturn(List.of(e1, e2));
        when(serviceRepository.findByBusiness_IdAndActiveTrue(businessId)).thenReturn(List.of(s1, s2));

        service.deleteBusiness(businessId, OWNER);

        // The business and all its employees and services are soft-deleted; nothing is hard-deleted.
        assertThat(business.isActive()).isFalse();
        assertThat(e1.isActive()).isFalse();
        assertThat(e2.isActive()).isFalse();
        assertThat(s1.isActive()).isFalse();
        assertThat(s2.isActive()).isFalse();
        verify(employeeRepository).saveAll(List.of(e1, e2));
        verify(serviceRepository).saveAll(List.of(s1, s2));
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
        verify(serviceRepository, never()).saveAll(any());
    }

    @Test
    void deleteBusiness_notFound_throws() {
        when(businessRepository.findByIdAndActiveTrue(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteBusiness(businessId, OWNER))
                .isInstanceOf(BusinessNotFoundException.class);
    }

    @Test
    void registerBusiness_geocodesAndStoresCoordinates() {
        BusinessRegistrationRequest request = new BusinessRegistrationRequest(
                "Acme Salon", null, BusinessCategory.BEAUTY, null, List.of(), null,
                "contact@acme.com", "0700000000",
                new AddressDto("Strada Memorandumului", 10, "Cluj-Napoca", "400114", "Cluj"));
        Business entity = Business.builder()
                .ownerEmail(OWNER).businessName("Acme Salon").primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000").businessCategory(BusinessCategory.BEAUTY)
                .physicalAddress(Address.builder()
                        .streetName("Strada Memorandumului").streetNumber(10)
                        .city("Cluj-Napoca").zipCode("400114").district("Cluj").build())
                .build();

        when(businessRepository.existsByPrimaryEmail("contact@acme.com")).thenReturn(false);
        when(businessMapper.toEntity(request, OWNER)).thenReturn(entity);
        when(geocodingService.geocode(anyString())).thenReturn(Optional.of(new GeoLocation(46.77, 23.59)));
        when(businessRepository.save(entity)).thenReturn(entity);

        service.registerBusiness(request, OWNER);

        // The address was geocoded and the coordinates stored on the entity before it was saved.
        assertThat(entity.getCoordinates()).isNotNull();
        assertThat(entity.getCoordinates().getLatitude()).isEqualTo(46.77);
        assertThat(entity.getCoordinates().getLongitude()).isEqualTo(23.59);
    }

    @Test
    void registerBusiness_geocodeFails_savesWithoutCoordinates() {
        BusinessRegistrationRequest request = new BusinessRegistrationRequest(
                "Acme Salon", null, BusinessCategory.BEAUTY, null, List.of(), null,
                "contact@acme.com", "0700000000",
                new AddressDto("Nowhere", 1, "Void", "000000", "Void"));
        Business entity = Business.builder()
                .ownerEmail(OWNER).businessName("Acme Salon").primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000").businessCategory(BusinessCategory.BEAUTY)
                .physicalAddress(Address.builder()
                        .streetName("Nowhere").streetNumber(1).city("Void").zipCode("000000").district("Void").build())
                .build();

        when(businessRepository.existsByPrimaryEmail("contact@acme.com")).thenReturn(false);
        when(businessMapper.toEntity(request, OWNER)).thenReturn(entity);
        when(geocodingService.geocode(anyString())).thenReturn(Optional.empty());
        when(businessRepository.save(entity)).thenReturn(entity);

        service.registerBusiness(request, OWNER);

        // A failed geocode leaves coordinates null, but the business still saves.
        assertThat(entity.getCoordinates()).isNull();
        verify(businessRepository).save(entity);
    }
}
