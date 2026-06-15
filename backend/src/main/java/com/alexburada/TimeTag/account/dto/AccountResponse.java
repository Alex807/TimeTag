package com.alexburada.TimeTag.account.dto;

import com.alexburada.TimeTag.account.enums.UserRole;

import java.util.UUID;

/**
 * The resolved account. {@code phoneRequired} centralizes the rule that owners
 * are exempt from phone verification, so the frontend doesn't re-derive it.
 */
public record AccountResponse(
        UUID id,
        String email,
        UserRole role,
        boolean phoneVerified,
        boolean phoneRequired
) {}
