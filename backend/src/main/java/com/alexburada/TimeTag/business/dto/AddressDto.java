package com.alexburada.TimeTag.business.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record AddressDto(
        @NotBlank(message = "Street name is required")
        String streetName,

        @Positive(message = "Street number need to be positive")
        @Max(value = 500, message = "Street number can't exceed 500")
        int streetNumber,

        @NotBlank(message = "City is required")
        String city,

        @NotBlank(message = "Zip code is required")
        String zipCode,

        @NotBlank(message = "District is required")
        String district
) {}
