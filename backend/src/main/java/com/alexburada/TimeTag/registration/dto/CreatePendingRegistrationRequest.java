package com.alexburada.TimeTag.registration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePendingRegistrationRequest(
        @NotBlank(message = "Token value is required")
        String tokenValue,

        @Size(max = 512, message = "Image URL must not exceed 512 characters")
        String employeeImage
) {}

