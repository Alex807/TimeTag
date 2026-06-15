package com.alexburada.TimeTag.phoneverification.service;

import com.alexburada.TimeTag.phoneverification.dto.PhoneVerificationResponse;

import java.util.UUID;

public interface PhoneVerificationService {

    /**
     * Sets/updates the account's phone number, generates a fresh verification
     * code, and sends it via SMS. Subject to a resend cooldown.
     */
    PhoneVerificationResponse requestCode(UUID accountId, String phoneNumber);

    /**
     * Checks a submitted code against the account's active code and, on
     * success, marks the phone number as verified.
     */
    PhoneVerificationResponse confirmCode(UUID accountId, String code);
}
