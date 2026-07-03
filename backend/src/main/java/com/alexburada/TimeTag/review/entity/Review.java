package com.alexburada.TimeTag.review.entity;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.registration.entity.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * A client's review of a completed appointment: a 1–5 star rating with an optional comment. The
 * review is written about the specific {@link Employee} (professional) who performed the service, so
 * ratings can be aggregated per-professional as well as per-business. One review per appointment
 * (enforced by the unique {@code appointment_id}); the client may edit or delete their own.
 */
@Entity
@Table(name = "review")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    /** The professional the review is about (the appointment's employee). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

    /** The reviewed appointment. Unique, so a given appointment can be reviewed only once. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    /** Google email of the reviewing client (identity comes from the verified token). */
    @Column(nullable = false, length = 254)
    private String clientEmail;

    @Column(length = 200)
    private String clientName;

    /** Snapshot of the reviewer's profile photo at review time (from the verified token), or null. */
    @Column(length = 512)
    private String clientImageUrl;

    /** Star rating, 1–5 (validated on the request DTO). */
    @Column(nullable = false)
    private int rating;

    @Column(length = 1000)
    private String comment;

    /** The business owner's public reply to this review (null until they respond). */
    @Column(length = 1000)
    private String ownerReply;

    /** When the owner last replied to this review, or null if they never have. */
    @Column
    private Instant ownerReplyAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
