package com.alexburada.TimeTag.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or updating a review. {@code rating} is required (1–5); an omitted rating
 * arrives as 0 and is rejected by {@code @Min}. The comment is optional.
 */
public record ReviewRequest(

        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        int rating,

        @Size(max = 1000, message = "Comment must not exceed 1000 characters")
        String comment
) {}
