package com.alexburada.TimeTag.phoneverification.entity;

import com.alexburada.TimeTag.registration.entity.Employee;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * A short-lived, single-use SMS verification code for an employee's phone
 * number. Mirrors the throwaway {@code RegistrationToken} pattern (raw
 * {@code UUID} reference, hard-deletable) rather than a JPA association, since
 * this record carries no history worth keeping once it is consumed or expires.
 * The link to the owning employee is a real lazy {@code @ManyToOne} FK.
 */
@Entity
@Table(name = "phone_verification_code")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneVerificationCode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    /**
     * The employee whose phone number this code verifies. Lazy-loaded; never
     * dereferenced outside a transaction (open-in-view is off).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    /**
     * The number this code was sent to, in E.164 form (e.g. +407XXXXXXXX).
     * Stored on the code so a later number change can't accidentally verify
     * an old code against a new number.
     */
    @Column(nullable = false, length = 20)
    private String phoneNumber;

    /**
     * Hash of the numeric code — the plaintext code is never persisted.
     */
    @Column(nullable = false, length = 100)
    private String codeHash;

    @Column(nullable = false)
    private Instant expiresAt;

    /**
     * How many times this code has been submitted (for brute-force limiting).
     */
    @Column(nullable = false)
    private int attemptCount;

    /**
     * Maximum allowed submissions before the code is rejected outright.
     */
    @Column(nullable = false)
    private int maxAttempts;

    /**
     * Set true once the code has been used successfully; a consumed code
     * cannot be reused.
     */
    @Column(nullable = false)
    private boolean consumed;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * When the code was last sent over SMS, used to enforce a resend cooldown.
     */
    @Column(nullable = false)
    private Instant lastSentAt;
}
