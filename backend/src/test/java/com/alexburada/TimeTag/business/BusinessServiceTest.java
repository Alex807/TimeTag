package com.alexburada.TimeTag.business;

import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.business.service.BusinessServiceImpl;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusinessServiceTest {

    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private BusinessMapper businessMapper;

    @InjectMocks
    private BusinessServiceImpl service;

    private UUID businessId;
    private Business business;

    @BeforeEach
    void setUp() {
        businessId = UUID.randomUUID();
        business = Business.builder()
                .id(businessId)
                .ownerEmail("owner@example.com")
                .businessName("Acme Salon")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.BEAUTY)
                .currency(SupportedCurrency.RON)
                .build();
    }

    @Test
    void getBusinessSummary_succeeds() {
        BusinessSummaryResponse summary = new BusinessSummaryResponse(
                businessId, "Acme Salon", null, BusinessCategory.BEAUTY, null, SupportedCurrency.RON);
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(businessMapper.toSummary(business)).thenReturn(summary);

        BusinessSummaryResponse result = service.getBusinessSummary(businessId);

        assertThat(result.businessName()).isEqualTo("Acme Salon");
    }

    @Test
    void getBusinessSummary_notFound_throws() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBusinessSummary(businessId))
                .isInstanceOf(BusinessNotFoundException.class);
    }
}
