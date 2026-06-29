package com.alexburada.TimeTag.account.dto;

import com.alexburada.TimeTag.account.enums.UserRole;

import java.util.UUID;

/**
 * The full account profile shown on the account-details page: identity + role (read-only) plus the
 * editable display fields, the (optionally verified) phone, and the self-written description.
 */
public record AccountProfileResponse(
        UUID id,
        String email,
        UserRole role,
        String firstName,
        String lastName,
        String imageUrl,
        String description,
        String phoneNumber,
        boolean phoneVerified
) {}
