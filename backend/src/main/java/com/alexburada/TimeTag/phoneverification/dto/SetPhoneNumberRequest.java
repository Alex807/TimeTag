package com.alexburada.TimeTag.phoneverification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request to set/update a phone number and trigger a verification code.
 *
 * <p>The pattern is the first-line guard for the common Romanian mobile formats
 * (with optional spaces/dashes); the service then normalizes the value to E.164
 * (+407XXXXXXXX), which remains the single source of truth for the stored form.
 */
public record SetPhoneNumberRequest(
        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = "^(\\+?40|0040|0)[\\s-]?7\\d{2}[\\s-]?\\d{3}[\\s-]?\\d{3}$",
                message = "Enter a valid Romanian mobile number (e.g. 0712 345 678 or +40712345678)"
        )
        String phoneNumber
) {}
