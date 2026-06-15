package com.alexburada.TimeTag.phoneverification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request to confirm a previously sent verification code. The 6-digit pattern
 * matches the default {@code timetag.sms.code-length}; the service performs the
 * authoritative match against the stored code.
 */
public record ConfirmPhoneCodeRequest(
        @NotBlank(message = "Verification code is required")
        @Pattern(regexp = "\\d{6}", message = "Verification code must be 6 digits")
        String code
) {}
