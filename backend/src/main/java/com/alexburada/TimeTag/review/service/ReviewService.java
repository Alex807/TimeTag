package com.alexburada.TimeTag.review.service;

import com.alexburada.TimeTag.review.dto.ProfessionalReviewSummaryResponse;
import com.alexburada.TimeTag.review.dto.ReviewReplyRequest;
import com.alexburada.TimeTag.review.dto.ReviewRequest;
import com.alexburada.TimeTag.review.dto.ReviewResponse;
import com.alexburada.TimeTag.review.dto.ReviewSummaryResponse;

import java.util.List;
import java.util.UUID;

public interface ReviewService {

    /** The client leaves a review for their own COMPLETED appointment (one per appointment). */
    ReviewResponse createReview(UUID appointmentId, String clientEmail, String clientImageUrl, ReviewRequest request);

    /** The client edits their own review. */
    ReviewResponse updateReview(UUID appointmentId, String clientEmail, ReviewRequest request);

    /** The client deletes their own review. */
    void deleteReview(UUID appointmentId, String clientEmail);

    /** The caller's own review for an appointment (404 if they have not reviewed it). */
    ReviewResponse getMyReview(UUID appointmentId, String clientEmail);

    /** All reviews for a business, newest first (public). */
    List<ReviewResponse> getBusinessReviews(UUID businessId);

    /** A business's aggregate rating (public). */
    ReviewSummaryResponse getBusinessSummary(UUID businessId);

    /** Per-professional aggregate ratings within a business (public). */
    List<ProfessionalReviewSummaryResponse> getProfessionalSummaries(UUID businessId);

    /** The business owner publicly replies to a review of their business (creates or updates the reply). */
    ReviewResponse replyToReview(UUID reviewId, String ownerEmail, ReviewReplyRequest request);

    /** The business owner removes their reply from a review. */
    void deleteReply(UUID reviewId, String ownerEmail);
}
