package com.alexburada.TimeTag.review.mapper;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.review.dto.ReviewResponse;
import com.alexburada.TimeTag.review.entity.Review;
import org.springframework.stereotype.Component;

/**
 * Hand-written entity ↔ DTO mapping for reviews (no MapStruct, to match the rest of the codebase).
 * A new review copies the business/employee/service/client from the appointment it belongs to, so
 * those are always consistent with the booking that is being reviewed.
 */
@Component
public class ReviewMapper {

    /**
     * Builds a fresh review for a completed appointment (associations taken from the appointment).
     * The reviewer's photo is a snapshot passed in from the verified token at review time.
     */
    public Review toEntity(Appointment appointment, int rating, String comment, String clientImageUrl) {
        return Review.builder()
                .business(appointment.getBusiness())
                .employee(appointment.getEmployee())
                .service(appointment.getService())
                .appointment(appointment)
                .clientEmail(appointment.getClientEmail())
                .clientName(appointment.getClientName())
                .clientImageUrl(clientImageUrl)
                .rating(rating)
                .comment(comment)
                .build();
    }

    public ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getAppointment().getId(),
                review.getBusiness().getId(),
                review.getEmployee().getId(),
                review.getEmployee().getName(),
                review.getService().getId(),
                review.getService().getName(),
                review.getRating(),
                review.getComment(),
                review.getOwnerReply(),
                review.getOwnerReplyAt(),
                review.getClientName(),
                review.getClientImageUrl(),
                review.getCreatedAt()
        );
    }
}
