package com.alexburada.TimeTag.phoneverification.dto;

import com.alexburada.TimeTag.phoneverification.enums.PhoneVerificationStatus;

import java.time.Instant;

/**
 * Result of a phone-verification action. {@code expiresAt} is populated when a
 * code is sent and {@code null} once the number is verified. The number is
 * always returned masked so the full value is never echoed back.
 */
public record PhoneVerificationResponse(
        PhoneVerificationStatus status,
        String maskedPhoneNumber,
        Instant expiresAt
) {
}
