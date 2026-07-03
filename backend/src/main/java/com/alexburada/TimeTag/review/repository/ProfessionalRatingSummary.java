package com.alexburada.TimeTag.review.repository;

import java.util.UUID;

/**
 * Spring Data projection for one professional's aggregate rating within a business. Only employees
 * with at least one review are returned, so {@code averageRating} is never null here.
 */
public interface ProfessionalRatingSummary {

    UUID getEmployeeId();

    Double getAverageRating();

    long getReviewCount();
}
