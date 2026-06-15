package com.alexburada.TimeTag.registration.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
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

    // Phone number in E.164 form (e.g. +407XXXXXXXX). Nullable until the
    // employee provides and verifies it. Romania-only for now.
    @Column(length = 20)
    private String phoneNumber;

    // Whether the phone number above has been confirmed via an SMS code.
    // DB default keeps `ddl-auto: update` from failing when the column is
    // added to a table that already has rows.
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean phoneVerified;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}

