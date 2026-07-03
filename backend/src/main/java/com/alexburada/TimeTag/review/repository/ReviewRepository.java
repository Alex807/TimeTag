package com.alexburada.TimeTag.review.repository;

import com.alexburada.TimeTag.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {

    /** The single review of an appointment, if the client has written one. */
    Optional<Review> findByAppointment_Id(UUID appointmentId);

    /** Whether an appointment has already been reviewed (guards against a second review). */
    boolean existsByAppointment_Id(UUID appointmentId);

    /**
     * All reviews for a business, newest first. The employee and service are join-fetched so the
     * mapper can read their names without an N+1.
     */
    @Query("""
            select r from Review r
            join fetch r.employee
            join fetch r.service
            where r.business.id = :businessId
            order by r.createdAt desc
            """)
    List<Review> findBusinessReviews(@Param("businessId") UUID businessId);

    /**
     * A business's aggregate rating: the average of all its reviews and how many there are. The
     * aggregate always returns one row — {@code averageRating} is null when the business has no
     * reviews yet (handled in the service).
     */
    @Query("""
            select avg(r.rating) as averageRating, count(r) as reviewCount
            from Review r
            where r.business.id = :businessId
            """)
    BusinessRatingSummary summarizeBusiness(@Param("businessId") UUID businessId);

    /**
     * Per-professional aggregate ratings within a business: one row per employee who has at least
     * one review. Employees with no reviews are simply absent from the result.
     */
    @Query("""
            select r.employee.id as employeeId, avg(r.rating) as averageRating, count(r) as reviewCount
            from Review r
            where r.business.id = :businessId
            group by r.employee.id
            """)
    List<ProfessionalRatingSummary> summarizeProfessionalsByBusiness(@Param("businessId") UUID businessId);
}
