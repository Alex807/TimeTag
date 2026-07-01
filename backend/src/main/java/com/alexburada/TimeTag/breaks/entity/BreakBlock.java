package com.alexburada.TimeTag.breaks.entity;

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

import java.time.Instant;
import java.util.UUID;

/**
 * A one-off block of time an employee marks as unavailable in their own calendar (a break, errand or
 * time off). It is subtracted from the slot engine exactly like a confirmed appointment, so no client
 * can book over it. Times are stored as UTC {@link Instant}; the app renders them in Europe/Bucharest.
 *
 * <p>A break carries no history worth keeping, so it is hard-deleted when removed (unlike the
 * soft-deleted business/employee/service records).
 */
@Entity
@Table(name = "break_block")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BreakBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private Instant startTime;

    @Column(nullable = false)
    private Instant endTime;

    /** Optional short note shown only to the employee (e.g. "Lunch", "Dentist"). */
    @Column(length = 200)
    private String reason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
