package com.alexburada.TimeTag.registration.dto;

import jakarta.validation.constraints.Size;

public record UpdateEmployeeRequest(

        @Size(max = 255, message = "Description must not exceed 255 characters")
        String description
) {}
