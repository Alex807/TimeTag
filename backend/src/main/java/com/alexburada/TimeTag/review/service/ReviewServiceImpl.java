package com.alexburada.TimeTag.review.service;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.ReviewAccessException;
import com.alexburada.TimeTag.exception.ReviewAlreadyExistsException;
import com.alexburada.TimeTag.exception.ReviewNotAllowedException;
import com.alexburada.TimeTag.exception.ReviewNotFoundException;
import com.alexburada.TimeTag.review.dto.ProfessionalReviewSummaryResponse;
import com.alexburada.TimeTag.review.dto.ReviewReplyRequest;
import com.alexburada.TimeTag.review.dto.ReviewRequest;
import com.alexburada.TimeTag.review.dto.ReviewResponse;
import com.alexburada.TimeTag.review.dto.ReviewSummaryResponse;
import com.alexburada.TimeTag.review.entity.Review;
import com.alexburada.TimeTag.review.mapper.ReviewMapper;
import com.alexburada.TimeTag.review.repository.BusinessRatingSummary;
import com.alexburada.TimeTag.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final AppointmentRepository appointmentRepository;
    private final ReviewMapper reviewMapper;
    private final Clock clock;

    @Override
    @Transactional
    public ReviewResponse createReview(UUID appointmentId, String clientEmail, String clientImageUrl, ReviewRequest request) {
        Appointment appointment = loadOwnAppointment(appointmentId, clientEmail);

        // Only a finished appointment can be reviewed — you rate a service you actually received.
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ReviewNotAllowedException("You can only review a completed appointment.");
        }
        if (reviewRepository.existsByAppointment_Id(appointmentId)) {
            throw new ReviewAlreadyExistsException("You have already reviewed this appointment.");
        }

        Review review = reviewMapper.toEntity(appointment, request.rating(), request.comment(), clientImageUrl);
        Review saved = reviewRepository.save(review);
        return reviewMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ReviewResponse updateReview(UUID appointmentId, String clientEmail, ReviewRequest request) {
        Review review = loadOwnReview(appointmentId, clientEmail);
        review.setRating(request.rating());
        review.setComment(request.comment());
        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public void deleteReview(UUID appointmentId, String clientEmail) {
        Review review = loadOwnReview(appointmentId, clientEmail);
        reviewRepository.delete(review);
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewResponse getMyReview(UUID appointmentId, String clientEmail) {
        return reviewMapper.toResponse(loadOwnReview(appointmentId, clientEmail));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> getBusinessReviews(UUID businessId) {
        return reviewRepository.findBusinessReviews(businessId)
                .stream()
                .map(reviewMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewSummaryResponse getBusinessSummary(UUID businessId) {
        BusinessRatingSummary summary = reviewRepository.summarizeBusiness(businessId);
        return new ReviewSummaryResponse(roundHalfUp(summary.getAverageRating()), summary.getReviewCount());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfessionalReviewSummaryResponse> getProfessionalSummaries(UUID businessId) {
        return reviewRepository.summarizeProfessionalsByBusiness(businessId)
                .stream()
                .map(s -> new ProfessionalReviewSummaryResponse(
                        s.getEmployeeId(), roundHalfUp(s.getAverageRating()), s.getReviewCount()))
                .toList();
    }

    @Override
    @Transactional
    public ReviewResponse replyToReview(UUID reviewId, String ownerEmail, ReviewReplyRequest request) {
        Review review = loadReviewForOwner(reviewId, ownerEmail);
        review.setOwnerReply(request.reply().trim());
        review.setOwnerReplyAt(Instant.now(clock));
        return reviewMapper.toResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public void deleteReply(UUID reviewId, String ownerEmail) {
        Review review = loadReviewForOwner(reviewId, ownerEmail);
        review.setOwnerReply(null);
        review.setOwnerReplyAt(null);
        reviewRepository.save(review);
    }

    /** Loads a review by id and verifies the caller owns the business it belongs to (reply / delete-reply). */
    private Review loadReviewForOwner(UUID reviewId, String ownerEmail) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException(
                        "Review with id '" + reviewId + "' not found."));
        if (!review.getBusiness().getOwnerEmail().equalsIgnoreCase(ownerEmail)) {
            throw new BusinessOwnershipException("You can only reply to reviews of your own business.");
        }
        return review;
    }

    /** Loads an appointment and verifies the caller owns it (used before creating a review). */
    private Appointment loadOwnAppointment(UUID appointmentId, String clientEmail) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment with id '" + appointmentId + "' not found."));
        if (!appointment.getClientEmail().equalsIgnoreCase(clientEmail)) {
            throw new AppointmentAccessException("You can only review your own appointments.");
        }
        return appointment;
    }

    /** Loads the review of an appointment and verifies the caller wrote it (edit/delete/read-own). */
    private Review loadOwnReview(UUID appointmentId, String clientEmail) {
        Review review = reviewRepository.findByAppointment_Id(appointmentId)
                .orElseThrow(() -> new ReviewNotFoundException(
                        "No review found for appointment '" + appointmentId + "'."));
        if (!review.getClientEmail().equalsIgnoreCase(clientEmail)) {
            throw new ReviewAccessException("You can only manage your own review.");
        }
        return review;
    }

    /** Rounds an average to one decimal (e.g. 4.6667 → 4.7); a null average (no reviews) becomes 0. */
    private double roundHalfUp(Double average) {
        return average == null ? 0.0 : Math.round(average * 10.0) / 10.0;
    }
}
