package com.alexburada.TimeTag.review.controller;

import com.alexburada.TimeTag.review.dto.ProfessionalReviewSummaryResponse;
import com.alexburada.TimeTag.review.dto.ReviewReplyRequest;
import com.alexburada.TimeTag.review.dto.ReviewRequest;
import com.alexburada.TimeTag.review.dto.ReviewResponse;
import com.alexburada.TimeTag.review.dto.ReviewSummaryResponse;
import com.alexburada.TimeTag.review.service.ReviewService;
import com.alexburada.TimeTag.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Reviews and ratings. The write/own-read endpoints live under the appointment being reviewed and
 * require authentication (identity from the verified token); the aggregate reads live under the
 * business and are public (opened in {@code SecurityConfig}) so anonymous visitors see ratings while
 * browsing. Paths are declared per-method because they span two prefixes.
 */
@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** POST /api/v1/appointments/{appointmentId}/review — the client reviews their completed appointment. */
    @PostMapping("/api/v1/appointments/{appointmentId}/review")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ReviewRequest request
    ) {
        ReviewResponse response = reviewService.createReview(appointmentId, user.email(), user.picture(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** PUT /api/v1/appointments/{appointmentId}/review — the client edits their own review. */
    @PutMapping("/api/v1/appointments/{appointmentId}/review")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ReviewRequest request
    ) {
        return ResponseEntity.ok(reviewService.updateReview(appointmentId, user.email(), request));
    }

    /** DELETE /api/v1/appointments/{appointmentId}/review — the client deletes their own review. */
    @DeleteMapping("/api/v1/appointments/{appointmentId}/review")
    public ResponseEntity<Void> deleteReview(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        reviewService.deleteReview(appointmentId, user.email());
        return ResponseEntity.noContent().build();
    }

    /** GET /api/v1/appointments/{appointmentId}/review — the caller's own review (404 if none yet). */
    @GetMapping("/api/v1/appointments/{appointmentId}/review")
    public ResponseEntity<ReviewResponse> getMyReview(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(reviewService.getMyReview(appointmentId, user.email()));
    }

    /** PUT /api/v1/reviews/{reviewId}/reply — the business owner replies to a review (owner-gated). */
    @PutMapping("/api/v1/reviews/{reviewId}/reply")
    public ResponseEntity<ReviewResponse> replyToReview(
            @PathVariable UUID reviewId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ReviewReplyRequest request
    ) {
        return ResponseEntity.ok(reviewService.replyToReview(reviewId, user.email(), request));
    }

    /** DELETE /api/v1/reviews/{reviewId}/reply — the business owner removes their reply (owner-gated). */
    @DeleteMapping("/api/v1/reviews/{reviewId}/reply")
    public ResponseEntity<Void> deleteReply(
            @PathVariable UUID reviewId,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        reviewService.deleteReply(reviewId, user.email());
        return ResponseEntity.noContent().build();
    }

    /** GET /api/v1/businesses/{businessId}/reviews — public list of a business's reviews, newest first. */
    @GetMapping("/api/v1/businesses/{businessId}/reviews")
    public ResponseEntity<List<ReviewResponse>> getBusinessReviews(@PathVariable UUID businessId) {
        return ResponseEntity.ok(reviewService.getBusinessReviews(businessId));
    }

    /** GET /api/v1/businesses/{businessId}/reviews/summary — public aggregate rating for a business. */
    @GetMapping("/api/v1/businesses/{businessId}/reviews/summary")
    public ResponseEntity<ReviewSummaryResponse> getBusinessSummary(@PathVariable UUID businessId) {
        return ResponseEntity.ok(reviewService.getBusinessSummary(businessId));
    }

    /** GET /api/v1/businesses/{businessId}/professionals/reviews/summary — public per-professional ratings. */
    @GetMapping("/api/v1/businesses/{businessId}/professionals/reviews/summary")
    public ResponseEntity<List<ProfessionalReviewSummaryResponse>> getProfessionalSummaries(
            @PathVariable UUID businessId
    ) {
        return ResponseEntity.ok(reviewService.getProfessionalSummaries(businessId));
    }
}
