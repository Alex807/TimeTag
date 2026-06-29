package com.alexburada.TimeTag.account.dto;

import com.alexburada.TimeTag.account.enums.UserRole;

import java.util.UUID;

/**
 * The resolved account, returned right after login. {@code phoneRequired} centralizes the rule that
 * owners/admins are exempt from phone verification, so the frontend doesn't re-derive it. The display
 * fields (name + avatar) let the nav render the profile without a second call.
 */
public record AccountResponse(
        UUID id,
        String email,
        UserRole role,
        boolean phoneVerified,
        boolean phoneRequired,
        String firstName,
        String lastName,
        String imageUrl
) {}
