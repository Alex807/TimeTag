package com.alexburada.TimeTag.registration.service;

import com.alexburada.TimeTag.registration.dto.CreateRegistrationTokenRequest;
import com.alexburada.TimeTag.registration.dto.RegistrationTokenResponse;

import java.util.UUID;

public interface RegistrationTokenService {

    RegistrationTokenResponse createToken(CreateRegistrationTokenRequest request);

    RegistrationTokenResponse getToken(UUID tokenId);

    void deactivateToken(UUID tokenId, String requesterEmail);
}

