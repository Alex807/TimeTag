package com.alexburada.TimeTag.business.dto;

import com.alexburada.TimeTag.business.enums.BusinessCategory;

import java.util.List;
import java.util.UUID;

/**
 * The public-facing slice of a business shown to clients (no owner/contact internals).
 */
public record BusinessSummaryResponse(
        UUID id,
        String businessName,
        String businessLogo,
        /** Cloudinary URLs of the gallery photos, in display order (empty when none). */
        List<String> galleryImages,
        BusinessCategory category,
        AddressDto address,
        /** Geocoded map coordinates; null when the address couldn't be geocoded. */
        Double latitude,
        Double longitude,
        /** Public contact phone shown to clients on the business page and appointment detail. */
        String primaryPhoneNumber
) {}
