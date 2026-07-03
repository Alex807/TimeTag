package com.alexburada.TimeTag.review;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import com.alexburada.TimeTag.appointment.repository.AppointmentRepository;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.exception.AppointmentAccessException;
import com.alexburada.TimeTag.exception.AppointmentNotFoundException;
import com.alexburada.TimeTag.exception.BusinessOwnershipException;
import com.alexburada.TimeTag.exception.ReviewAccessException;
import com.alexburada.TimeTag.exception.ReviewAlreadyExistsException;
import com.alexburada.TimeTag.exception.ReviewNotAllowedException;
import com.alexburada.TimeTag.exception.ReviewNotFoundException;
import com.alexburada.TimeTag.review.dto.ReviewReplyRequest;
import com.alexburada.TimeTag.review.dto.ReviewRequest;
import com.alexburada.TimeTag.review.dto.ReviewResponse;
import com.alexburada.TimeTag.review.dto.ReviewSummaryResponse;
import com.alexburada.TimeTag.review.entity.Review;
import com.alexburada.TimeTag.review.mapper.ReviewMapper;
import com.alexburada.TimeTag.review.repository.BusinessRatingSummary;
import com.alexburada.TimeTag.review.repository.ReviewRepository;
import com.alexburada.TimeTag.review.service.ReviewServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private Clock clock;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private static final String CLIENT = "client@example.com";

    private UUID appointmentId;
    private Appointment completedAppointment;

    @BeforeEach
    void setUp() {
        appointmentId = UUID.randomUUID();
        completedAppointment = Appointment.builder()
                .id(appointmentId)
                .clientEmail(CLIENT)
                .status(AppointmentStatus.COMPLETED)
                .build();
    }

    @Test
    void createReview_savesReview_whenAppointmentCompletedAndUnreviewed() {
        ReviewRequest request = new ReviewRequest(5, "Great service");
        Review entity = new Review();
        Review saved = new Review();
        ReviewResponse response = sampleResponse();

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(completedAppointment));
        when(reviewRepository.existsByAppointment_Id(appointmentId)).thenReturn(false);
        when(reviewMapper.toEntity(completedAppointment, 5, "Great service", "http://pic/avatar.jpg")).thenReturn(entity);
        when(reviewRepository.save(entity)).thenReturn(saved);
        when(reviewMapper.toResponse(saved)).thenReturn(response);

        ReviewResponse result = reviewService.createReview(appointmentId, CLIENT, "http://pic/avatar.jpg", request);

        assertThat(result).isEqualTo(response);
        verify(reviewRepository).save(entity);
    }

    @Test
    void createReview_throwsNotFound_whenAppointmentMissing() {
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.createReview(appointmentId, CLIENT, "n", new ReviewRequest(4, null)))
                .isInstanceOf(AppointmentNotFoundException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void createReview_throwsAccess_whenNotCallersAppointment() {
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(completedAppointment));

        assertThatThrownBy(() -> reviewService.createReview(appointmentId, "someone@else.com", "n", new ReviewRequest(4, null)))
                .isInstanceOf(AppointmentAccessException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void createReview_throwsNotAllowed_whenAppointmentNotCompleted() {
        Appointment confirmed = Appointment.builder()
                .id(appointmentId)
                .clientEmail(CLIENT)
                .status(AppointmentStatus.CONFIRMED)
                .build();
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(confirmed));

        assertThatThrownBy(() -> reviewService.createReview(appointmentId, CLIENT, "n", new ReviewRequest(4, null)))
                .isInstanceOf(ReviewNotAllowedException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void createReview_throwsAlreadyExists_whenAppointmentAlreadyReviewed() {
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(completedAppointment));
        when(reviewRepository.existsByAppointment_Id(appointmentId)).thenReturn(true);

        assertThatThrownBy(() -> reviewService.createReview(appointmentId, CLIENT, "n", new ReviewRequest(4, null)))
                .isInstanceOf(ReviewAlreadyExistsException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateReview_updatesRatingAndComment_whenOwnedByCaller() {
        Review existing = ownReview();
        when(reviewRepository.findByAppointment_Id(appointmentId)).thenReturn(Optional.of(existing));
        when(reviewRepository.save(existing)).thenReturn(existing);
        when(reviewMapper.toResponse(existing)).thenReturn(sampleResponse());

        reviewService.updateReview(appointmentId, CLIENT, new ReviewRequest(2, "Changed my mind"));

        assertThat(existing.getRating()).isEqualTo(2);
        assertThat(existing.getComment()).isEqualTo("Changed my mind");
        verify(reviewRepository).save(existing);
    }

    @Test
    void updateReview_throwsNotFound_whenNoReviewYet() {
        when(reviewRepository.findByAppointment_Id(appointmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.updateReview(appointmentId, CLIENT, new ReviewRequest(3, null)))
                .isInstanceOf(ReviewNotFoundException.class);
    }

    @Test
    void updateReview_throwsAccess_whenNotOwner() {
        Review someoneElses = Review.builder().clientEmail("other@example.com").rating(5).build();
        when(reviewRepository.findByAppointment_Id(appointmentId)).thenReturn(Optional.of(someoneElses));

        assertThatThrownBy(() -> reviewService.updateReview(appointmentId, CLIENT, new ReviewRequest(3, null)))
                .isInstanceOf(ReviewAccessException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void deleteReview_deletes_whenOwnedByCaller() {
        Review existing = ownReview();
        when(reviewRepository.findByAppointment_Id(appointmentId)).thenReturn(Optional.of(existing));

        reviewService.deleteReview(appointmentId, CLIENT);

        verify(reviewRepository).delete(existing);
    }

    @Test
    void deleteReview_throwsAccess_whenNotOwner() {
        Review someoneElses = Review.builder().clientEmail("other@example.com").build();
        when(reviewRepository.findByAppointment_Id(appointmentId)).thenReturn(Optional.of(someoneElses));

        assertThatThrownBy(() -> reviewService.deleteReview(appointmentId, CLIENT))
                .isInstanceOf(ReviewAccessException.class);
        verify(reviewRepository, never()).delete(any());
    }

    @Test
    void getBusinessSummary_roundsAverageToOneDecimal() {
        UUID businessId = UUID.randomUUID();
        when(reviewRepository.summarizeBusiness(businessId)).thenReturn(summary(4.6667, 3));

        ReviewSummaryResponse result = reviewService.getBusinessSummary(businessId);

        assertThat(result.averageRating()).isEqualTo(4.7);
        assertThat(result.reviewCount()).isEqualTo(3);
    }

    @Test
    void getBusinessSummary_returnsZero_whenNoReviews() {
        UUID businessId = UUID.randomUUID();
        when(reviewRepository.summarizeBusiness(businessId)).thenReturn(summary(null, 0));

        ReviewSummaryResponse result = reviewService.getBusinessSummary(businessId);

        assertThat(result.averageRating()).isEqualTo(0.0);
        assertThat(result.reviewCount()).isZero();
    }

    @Test
    void replyToReview_savesReply_whenCallerOwnsBusiness() {
        UUID reviewId = UUID.randomUUID();
        Business business = Business.builder().ownerEmail("owner@example.com").build();
        Review review = Review.builder().business(business).build();
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));
        when(reviewRepository.save(review)).thenReturn(review);
        when(reviewMapper.toResponse(review)).thenReturn(sampleResponse());
        when(clock.instant()).thenReturn(Instant.parse("2026-07-02T10:00:00Z"));

        reviewService.replyToReview(reviewId, "owner@example.com", new ReviewReplyRequest("Thanks for coming!"));

        assertThat(review.getOwnerReply()).isEqualTo("Thanks for coming!");
        assertThat(review.getOwnerReplyAt()).isEqualTo(Instant.parse("2026-07-02T10:00:00Z"));
        verify(reviewRepository).save(review);
    }

    @Test
    void replyToReview_throwsOwnership_whenCallerIsNotTheOwner() {
        UUID reviewId = UUID.randomUUID();
        Business business = Business.builder().ownerEmail("owner@example.com").build();
        Review review = Review.builder().business(business).build();
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.replyToReview(reviewId, "intruder@example.com", new ReviewReplyRequest("x")))
                .isInstanceOf(BusinessOwnershipException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void replyToReview_throwsNotFound_whenReviewMissing() {
        UUID reviewId = UUID.randomUUID();
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.replyToReview(reviewId, "owner@example.com", new ReviewReplyRequest("x")))
                .isInstanceOf(ReviewNotFoundException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void deleteReply_clearsReply_whenCallerOwnsBusiness() {
        UUID reviewId = UUID.randomUUID();
        Business business = Business.builder().ownerEmail("owner@example.com").build();
        Review review = Review.builder().business(business).ownerReply("old reply").build();
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        reviewService.deleteReply(reviewId, "owner@example.com");

        assertThat(review.getOwnerReply()).isNull();
        assertThat(review.getOwnerReplyAt()).isNull();
        verify(reviewRepository).save(review);
    }

    // --- helpers ---

    private Review ownReview() {
        return Review.builder().clientEmail(CLIENT).rating(5).comment("Nice").build();
    }

    private ReviewResponse sampleResponse() {
        return new ReviewResponse(UUID.randomUUID(), appointmentId, UUID.randomUUID(),
                UUID.randomUUID(), "Pro", UUID.randomUUID(), "Service", 5, "Great", null, null, "Client Name", null, Instant.now());
    }

    private BusinessRatingSummary summary(Double average, long count) {
        return new BusinessRatingSummary() {
            @Override
            public Double getAverageRating() {
                return average;
            }

            @Override
            public long getReviewCount() {
                return count;
            }
        };
    }
}
