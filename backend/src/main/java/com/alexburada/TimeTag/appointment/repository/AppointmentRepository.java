package com.alexburada.TimeTag.appointment.repository;

import com.alexburada.TimeTag.appointment.entity.Appointment;
import com.alexburada.TimeTag.appointment.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    /**
     * Appointments of a given status for an employee that start within [from, to). The slot engine
     * uses this (with CONFIRMED) to subtract booked time from the employee's working window.
     */
    List<Appointment> findByEmployee_IdAndStatusAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            UUID employeeId, AppointmentStatus status, Instant from, Instant to);

    /**
     * A client's own appointments of a status that OVERLAP the window [from, to) — across ALL
     * businesses. The slot engine uses this (with CONFIRMED) to hide times the client is already
     * booked, even at another business. Overlap: startTime &lt; to AND endTime &gt; from (so the
     * parameters are the window END first, then its START).
     */
    List<Appointment> findByClientEmailIgnoreCaseAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            String clientEmail, AppointmentStatus status, Instant to, Instant from);

    /**
     * A client's own appointments, newest first. The business/service/employee are fetched in the
     * same query (@EntityGraph) so the mapper can read their names without an N+1.
     */
    @EntityGraph(attributePaths = {"business", "service", "employee"})
    List<Appointment> findByClientEmailIgnoreCaseOrderByStartTimeDesc(String clientEmail);

    /**
     * An employee's appointments of a status that start within [from, to), service join-fetched,
     * ordered by time — feeds the owner's weekly calendar.
     */
    @Query("""
            select a from Appointment a
            join fetch a.service
            where a.employee.id = :employeeId
              and a.status = :status
              and a.startTime >= :from
              and a.startTime < :to
            order by a.startTime
            """)
    List<Appointment> findCalendarAppointments(
            @Param("employeeId") UUID employeeId,
            @Param("status") AppointmentStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to);

    /**
     * How many of the client's own appointments (of the given status) overlap the window
     * [start, end) — across ALL businesses. Used to stop a client double-booking themselves.
     * Half-open overlap: existing.start &lt; end AND existing.end &gt; start.
     */
    @Query("""
            select count(a) from Appointment a
            where lower(a.clientEmail) = lower(:clientEmail)
              and a.status = :status
              and a.startTime < :end
              and a.endTime > :start
            """)
    long countClientOverlapping(
            @Param("clientEmail") String clientEmail,
            @Param("status") AppointmentStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end);

    /**
     * Like {@link #countClientOverlapping} but ignoring one appointment — used when validating a
     * reschedule so the appointment being moved does not count as a conflict with itself.
     */
    @Query("""
            select count(a) from Appointment a
            where lower(a.clientEmail) = lower(:clientEmail)
              and a.status = :status
              and a.id <> :excludeId
              and a.startTime < :end
              and a.endTime > :start
            """)
    long countClientOverlappingExcluding(
            @Param("clientEmail") String clientEmail,
            @Param("status") AppointmentStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end,
            @Param("excludeId") UUID excludeId);

    /**
     * How many of an employee's appointments (of the given status) overlap the window [start, end):
     * existing.start &lt; end AND existing.end &gt; start. Note the parameter order mirrors that test —
     * pass the window end first, then its start. Used to stop a break overlapping a confirmed booking.
     */
    long countByEmployee_IdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID employeeId, AppointmentStatus status, Instant end, Instant start);

    /**
     * Appointments of a given status whose end time is before {@code cutoff}. The lifecycle job uses
     * this (with CONFIRMED) to mark elapsed appointments COMPLETED.
     */
    List<Appointment> findByStatusAndEndTimeLessThan(AppointmentStatus status, Instant cutoff);

    /** Count of appointments in a given status (admin dashboard). */
    long countByStatus(AppointmentStatus status);
}
