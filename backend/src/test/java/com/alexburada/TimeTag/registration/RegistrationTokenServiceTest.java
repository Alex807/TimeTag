package com.alexburada.TimeTag.registration;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.RegistrationTokenNotFoundException;
import com.alexburada.TimeTag.registration.dto.CreateRegistrationTokenRequest;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;
import com.alexburada.TimeTag.registration.entity.RegistrationToken;
import com.alexburada.TimeTag.registration.mapper.RegistrationMapper;
import com.alexburada.TimeTag.registration.repository.RegistrationTokenRepository;
import com.alexburada.TimeTag.registration.service.RegistrationTokenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationTokenServiceTest {

    @Mock
    private RegistrationTokenRepository tokenRepository;
    @Mock
    private BusinessRepository businessRepository;
    @Mock
    private RegistrationMapper registrationMapper;

    @InjectMocks
    private RegistrationTokenServiceImpl service;

    private UUID businessId;
    private Business business;
    private RegistrationToken token;

    @BeforeEach
    void setUp() {
        businessId = UUID.randomUUID();

        business = Business.builder()
                .id(businessId)
                .ownerEmail("owner@example.com")
                .businessName("Acme Corp")
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .businessCategory(BusinessCategory.RESTAURANT)
                .currency(SupportedCurrency.USD)
                .build();

        token = RegistrationToken.builder()
                .id(UUID.randomUUID())
                .businessId(businessId)
                .tokenValue("abc-12345")
                .maxUses(10)
                .usedCount(0)
                .active(true)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void createToken_succeeds() {
        CreateRegistrationTokenRequest request =
                new CreateRegistrationTokenRequest(businessId, "owner@example.com", 10);

        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(tokenRepository.save(any(RegistrationToken.class))).thenReturn(token);
        when(registrationMapper.toTokenResponse(token)).thenReturn(
                new RegistrationTokenResponse(token.getId(), businessId, "abc-12345", 10, 0, true, Instant.now()));

        RegistrationTokenResponse response = service.createToken(request);

        assertThat(response).isNotNull();
        assertThat(response.maxUses()).isEqualTo(10);
        assertThat(response.active()).isTrue();
        verify(tokenRepository).save(any(RegistrationToken.class));
    }

    @Test
    void createToken_businessNotFound_throws() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createToken(
                new CreateRegistrationTokenRequest(businessId, "owner@example.com", 5)))
                .isInstanceOf(BusinessNotFoundException.class);
    }

    @Test
    void createToken_wrongOwner_throws() {
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.createToken(
                new CreateRegistrationTokenRequest(businessId, "hacker@evil.com", 5)))
                .isInstanceOf(BusinessOwnershipException.class);
    }

    @Test
    void getToken_succeeds() {
        when(tokenRepository.findById(token.getId())).thenReturn(Optional.of(token));
        when(registrationMapper.toTokenResponse(token)).thenReturn(
                new RegistrationTokenResponse(token.getId(), businessId, "abc-12345", 10, 0, true, Instant.now()));

        RegistrationTokenResponse response = service.getToken(token.getId());

        assertThat(response.tokenValue()).isEqualTo("abc-12345");
    }

    @Test
    void getToken_notFound_throws() {
        UUID unknownId = UUID.randomUUID();
        when(tokenRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getToken(unknownId))
                .isInstanceOf(RegistrationTokenNotFoundException.class);
    }

    @Test
    void deactivateToken_succeeds() {
        when(tokenRepository.findById(token.getId())).thenReturn(Optional.of(token));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));
        when(tokenRepository.save(token)).thenReturn(token);

        service.deactivateToken(token.getId(), "owner@example.com");

        assertThat(token.isActive()).isFalse();
        verify(tokenRepository).save(token);
    }

    @Test
    void deactivateToken_wrongOwner_throws() {
        when(tokenRepository.findById(token.getId())).thenReturn(Optional.of(token));
        when(businessRepository.findById(businessId)).thenReturn(Optional.of(business));

        assertThatThrownBy(() -> service.deactivateToken(token.getId(), "hacker@evil.com"))
                .isInstanceOf(BusinessOwnershipException.class);
    }
}

