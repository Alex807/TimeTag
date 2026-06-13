package com.alexburada.TimeTag.registration.entity;

import com.alexburada.TimeTag.registration.enums.RegistrationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pending_employee_registration")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingEmployeeRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID businessId;

    @Column(nullable = false)
    private UUID registrationTokenId;

    @Column(nullable = false, length = 200)
    private String employeeName;

    @Column(length = 512)
    private String employeeImage;

    @Column(length = 254)
    private String employeeEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}

