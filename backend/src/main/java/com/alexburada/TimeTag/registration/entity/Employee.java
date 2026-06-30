package com.alexburada.TimeTag.registration.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "employee")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID businessId;

    @Column(nullable = false)
    private UUID pendingRegistrationId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 512)
    private String imageUrl;

    @Column(length = 254)
    private String email;

    /** Short role/headline shown to clients on the professional cards (e.g. "Nails Artist"). */
    @Column(length = 255)
    private String description;

    /**
     * Soft-delete flag: an employee owns appointment history, so "remove" flips this to false and
     * queries filter on active = true instead of deleting the row. The DB column default backfills
     * existing rows to true under ddl-auto.
     */
    @Column(nullable = false, columnDefinition = "boolean not null default true")
    @Builder.Default
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}

