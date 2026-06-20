package com.alexburada.TimeTag.offering.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignEmployeeRequest(

        @NotNull(message = "Employee id is required")
        UUID employeeId
) {}
