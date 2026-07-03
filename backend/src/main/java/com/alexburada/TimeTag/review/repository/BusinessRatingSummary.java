package com.alexburada.TimeTag.review.repository;

/**
 * Spring Data projection for a business's aggregate rating. {@code averageRating} is null when the
 * business has no reviews (the average of an empty set); callers coalesce it to 0.
 */
public interface BusinessRatingSummary {

    Double getAverageRating();

    long getReviewCount();
}
