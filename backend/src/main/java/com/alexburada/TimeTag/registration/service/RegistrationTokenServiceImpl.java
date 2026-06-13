package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.repository.BusinessRepository;
import com.alexburada.TimeTag.exception.BusinessNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.RegistrationTokenNotFoundException;
import com.alexburada.TimeTag.registration.dto.CreateRegistrationTokenRequest;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;
import com.alexburada.TimeTag.registration.entity.RegistrationToken;
import com.alexburada.TimeTag.registration.mapper.RegistrationMapper;
import com.alexburada.TimeTag.registration.repository.RegistrationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationTokenServiceImpl implements RegistrationTokenService {

    private final RegistrationTokenRepository tokenRepository;
    private final BusinessRepository businessRepository;
    private final RegistrationMapper registrationMapper;

    @Override
    public RegistrationTokenResponse createToken(CreateRegistrationTokenRequest request) {
        Business business = businessRepository.findById(request.businessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + request.businessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(request.ownerEmail())) {
            throw new BusinessOwnershipException("You do not have permission to create a token for this business.");
        }

        RegistrationToken token = RegistrationToken.builder()
                .businessId(request.businessId())
                .tokenValue(UUID.randomUUID().toString())
                .maxUses(request.maxUses())
                .usedCount(0)
                .active(true)
                .build();

        return registrationMapper.toTokenResponse(tokenRepository.save(token));
    }

    @Override
    public RegistrationTokenResponse getToken(UUID tokenId) {
        RegistrationToken token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new RegistrationTokenNotFoundException(
                        "Registration token with id '" + tokenId + "' not found."));
        return registrationMapper.toTokenResponse(token);
    }

    @Override
    public void deactivateToken(UUID tokenId, String requesterEmail) {
        RegistrationToken token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new RegistrationTokenNotFoundException(
                        "Registration token with id '" + tokenId + "' not found."));

        Business business = businessRepository.findById(token.getBusinessId())
                .orElseThrow(() -> new BusinessNotFoundException(
                        "Business with id '" + token.getBusinessId() + "' not found."));

        if (!business.getOwnerEmail().equalsIgnoreCase(requesterEmail)) {
            throw new BusinessOwnershipException("You do not have permission to deactivate this token.");
        }

        token.setActive(false);
        tokenRepository.save(token);
    }
}

