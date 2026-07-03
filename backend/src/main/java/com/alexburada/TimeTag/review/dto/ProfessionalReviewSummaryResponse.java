package com.alexburada.TimeTag.review.dto;

import java.util.UUID;

/** One professional's aggregate rating, keyed by employee id, for the booking "pick a pro" step. */
public record ProfessionalReviewSummaryResponse(
        UUID employeeId,
        double averageRating,
        long reviewCount
) {}
