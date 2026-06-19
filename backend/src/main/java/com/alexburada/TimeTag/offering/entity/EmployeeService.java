package com.alexburada.TimeTag.offering.entity;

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
import jakarta.persistence.UniqueConstraint;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Join entity linking an {@link Employee} to a {@link Service} they are able to perform.
 * It is a join table (despite the name) — not a Spring service. The unique constraint stops
 * the same employee being assigned to the same service twice.
 */
@Entity
@Table(
        name = "employee_service",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_employee_service_employee_service",
                columnNames = {"employee_id", "service_id"}
        )
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeService {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
