package com.alexburada.TimeTag.registration.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePendingRegistrationRequest(
        @NotBlank(message = "Token value is required")
        String tokenValue,

        @NotBlank(message = "Employee name is required")
        @Size(max = 200, message = "Employee name must not exceed 200 characters")
        String employeeName,

        @Size(max = 512, message = "Image URL must not exceed 512 characters")
        String employeeImage,

        @Email(message = "Employee email must be valid")
        @Size(max = 254, message = "Employee email must not exceed 254 characters")
        String employeeEmail
) {}

