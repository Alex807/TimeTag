package com.alexburada.TimeTag.offering.repository;

import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceRepository extends JpaRepository<Service, UUID> {

    /**
     * Active (non-soft-deleted) services for a business. The {@code Business_Id} path navigates
     * the @ManyToOne association to the business primary key.
     */
    List<Service> findByBusiness_IdAndActiveTrue(UUID businessId);

    Optional<Service> findByIdAndActiveTrue(UUID id);

    /**
     * Client service search: active services optionally filtered by category, an exact
     * (case-insensitive) business-city match, and a free-text term. The term matches loosely — a
     * service is a hit if its name contains the text (case-insensitive) <em>or</em> its category is
     * one of {@code qCats} (the categories whose name/label contains the text, computed in the
     * service layer). This lets "massage" surface MASSAGE services even when the owner named one
     * "Masaj suedez". The business is join-fetched so results can be grouped without an N+1 query;
     * ordered by business name for a stable result. Used for the "any time" path (no availability
     * constraint). When the term matches no category, {@code qCats} is empty and the {@code in}
     * clause simply contributes nothing.
     */
    @Query("""
            select s from Service s
            join fetch s.business b
            where s.active = true
              and b.active = true
              and (:category is null or s.category = :category)
              and (:q is null
                   or lower(s.name) like lower(concat('%', cast(:q as string), '%'))
                   or s.category in :qCats)
              and (:location is null or lower(b.physicalAddress.city) = lower(cast(:location as string)))
              and (:district is null or lower(b.physicalAddress.district) = lower(cast(:district as string)))
            order by b.businessName asc
            """)
    List<Service> searchActiveServices(@Param("q") String q,
                                       @Param("category") ServiceCategory category,
                                       @Param("qCats") Collection<ServiceCategory> qCats,
                                       @Param("location") String location,
                                       @Param("district") String district);

    /**
     * Same as {@link #searchActiveServices} but additionally requires the service to be available
     * in a time window: at least one employee who performs the service must have working hours on
     * the given weekday that overlap {@code [windowStart, windowEnd)}.
     *
     * <p>The overlap lives in an {@code exists} subquery (not a join) so the single-valued
     * {@code join fetch b} stays legal and rows are not duplicated. Half-open overlap test:
     * {@code start < windowEnd AND windowStart < end}. This is a lightweight "is the business open
     * then?" filter — it deliberately does <em>not</em> run the slot engine (existing appointments
     * are not considered here); real bookable slots are computed later on the business page.
     */
    @Query("""
            select s from Service s
            join fetch s.business b
            where s.active = true
              and b.active = true
              and (:category is null or s.category = :category)
              and (:q is null
                   or lower(s.name) like lower(concat('%', cast(:q as string), '%'))
                   or s.category in :qCats)
              and (:location is null or lower(b.physicalAddress.city) = lower(cast(:location as string)))
              and (:district is null or lower(b.physicalAddress.district) = lower(cast(:district as string)))
              and exists (
                  select 1 from EmployeeService es
                  join WorkingHours wh on wh.employee = es.employee
                  where es.service = s
                    and es.employee.active = true
                    and wh.dayOfWeek = :dow
                    and wh.startTime < :windowEnd
                    and :windowStart < wh.endTime
              )
            order by b.businessName asc
            """)
    List<Service> searchActiveServicesAvailable(@Param("q") String q,
                                                @Param("category") ServiceCategory category,
                                                @Param("qCats") Collection<ServiceCategory> qCats,
                                                @Param("location") String location,
                                                @Param("district") String district,
                                                @Param("dow") DayOfWeek dow,
                                                @Param("windowStart") LocalTime windowStart,
                                                @Param("windowEnd") LocalTime windowEnd);

    /**
     * Distinct active service names matching a prefix (case-insensitive), optionally narrowed to a
     * category. Powers the search bar's live suggestion dropdown. Ordered alphabetically; the
     * service layer caps the number returned.
     */
    @Query("""
            select distinct s.name from Service s
            where s.active = true
              and (:category is null or s.category = :category)
              and (:q is null or lower(s.name) like lower(concat(cast(:q as string), '%')))
            order by s.name asc
            """)
    List<String> suggestServiceNames(@Param("q") String q, @Param("category") ServiceCategory category);
}
