package com.alexburada.TimeTag.review.dto;

/**
 * A business's aggregate rating for public display. {@code averageRating} is 0 when there are no
 * reviews yet ({@code reviewCount} == 0), so the client can show a "No reviews yet" placeholder.
 */
public record ReviewSummaryResponse(
        double averageRating,
        long reviewCount
) {}
