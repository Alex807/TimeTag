package com.alexburada.TimeTag.business.dto;

import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.enums.SupportedCurrency;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BusinessRegistrationRequest(

        @NotBlank(message = "Owner email is required")
        @Email(message = "Owner email must be a valid email address")
        @Size(max = 254, message = "Owner email must not exceed 254 characters")
        String ownerEmail,

        @NotBlank(message = "Business name is required")
        @Size(max = 150, message = "Business name must not exceed 150 characters")
        String businessName,

        @Size(max = 150, message = "Legal name must not exceed 150 characters")
        String legalName,

        @NotNull(message = "Business category is required")
        BusinessCategory businessCategory,

        @Size(max = 512, message = "Logo URL must not exceed 512 characters")
        String businessLogo,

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
        AddressDto physicalAddress,

        @Size(max = 50, message = "Tax/VAT ID must not exceed 50 characters")
        String taxVatId,

        @NotNull(message = "Currency is required")
        SupportedCurrency currency
) {}
