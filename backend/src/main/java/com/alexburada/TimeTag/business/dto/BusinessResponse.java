package com.alexburada.TimeTag.business.dto;

import com.alexburada.TimeTag.business.enums.BusinessCategory;

import java.time.Instant;
import java.util.UUID;

public record BusinessResponse(
        UUID id,
        String ownerEmail,
        String businessName,
        String legalName,
        BusinessCategory businessCategory,
        String businessLogo,
        String websiteUrl,
        String primaryEmail,
        String primaryPhoneNumber,
        AddressDto physicalAddress,
        Instant createdAt
) {}
