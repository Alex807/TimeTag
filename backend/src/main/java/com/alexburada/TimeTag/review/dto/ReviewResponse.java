package com.alexburada.TimeTag.review.dto;

import java.time.Instant;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        UUID appointmentId,
        UUID businessId,
        UUID employeeId,
        String employeeName,
        UUID serviceId,
        String serviceName,
        int rating,
        String comment,
        String ownerReply,
        Instant ownerReplyAt,
        String clientName,
        String clientImageUrl,
        Instant createdAt
) {}
