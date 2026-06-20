package com.alexburada.TimeTag.business.dto;

import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;

import java.util.UUID;

/**
 * The public-facing slice of a business shown to clients (no owner/contact internals).
 */
public record BusinessSummaryResponse(
        UUID id,
        String businessName,
        String businessLogo,
        BusinessCategory category,
        AddressDto address,
        SupportedCurrency currency
) {}
