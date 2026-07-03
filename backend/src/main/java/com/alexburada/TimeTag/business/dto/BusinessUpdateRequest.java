package com.alexburada.TimeTag.business.dto;

import com.alexburada.TimeTag.business.enums.BusinessCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BusinessUpdateRequest(

        @NotBlank(message = "Business name is required")
        @Size(max = 150, message = "Business name must not exceed 150 characters")
        String businessName,

        @Size(max = 150, message = "Legal name must not exceed 150 characters")
        String legalName,

        @NotNull(message = "Business category is required")
        BusinessCategory businessCategory,

        @Size(max = 512, message = "Logo URL must not exceed 512 characters")
        String businessLogo,

        // Full replacement gallery: the URLs the business should have after the update, in display order
        // (kept existing URLs + any newly uploaded ones). Optional; capped at 10, each URL at 512 chars.
        @Size(max = 10, message = "A business can have at most 10 gallery images")
        List<@Size(max = 512, message = "Gallery image URL must not exceed 512 characters") String> galleryImages,

        @Size(max = 512, message = "Website URL must not exceed 512 characters")
        String websiteUrl,

        @NotBlank(message = "Primary email is required")
        @Email(message = "Primary email must be a valid email address")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String primaryEmail,

        @NotBlank(message = "Primary phone number is required")
        @Pattern(
                regexp = "^\\+?[0-9\\s\\-().]{7,30}$",
                message = "Primary phone number is not valid"
        )
        String primaryPhoneNumber,

        @NotNull(message = "Physical address is required")
        @Valid
        AddressDto physicalAddress
) {}
