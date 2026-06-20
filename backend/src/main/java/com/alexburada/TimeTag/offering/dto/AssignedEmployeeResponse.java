package com.alexburada.TimeTag.offering.dto;

import java.util.UUID;

public record AssignedEmployeeResponse(
        UUID employeeId,
        String name,
        String imageUrl
) {}
