package com.alexburada.TimeTag.phoneverification.service;

import com.alexburada.TimeTag.phoneverification.dto.PhoneVerificationResponse;

public interface PhoneVerificationService {

    /**
     * Sets/updates the account's phone number, generates a fresh verification
     * code, and sends it via SMS. Subject to a resend cooldown. The account is the
     * caller, identified by their verified email.
     */
    PhoneVerificationResponse requestCode(String email, String phoneNumber);

    /**
     * Checks a submitted code against the caller's active code and, on
     * success, marks their phone number as verified.
     */
    PhoneVerificationResponse confirmCode(String email, String code);
}
