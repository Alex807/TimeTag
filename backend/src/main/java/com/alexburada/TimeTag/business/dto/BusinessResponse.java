package com.alexburada.TimeTag.business.dto;

import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;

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
        String taxVatId,
        SupportedCurrency currency,
        Instant createdAt
) {}
