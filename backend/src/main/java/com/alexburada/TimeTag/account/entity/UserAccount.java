package com.alexburada.TimeTag.account.entity;

import com.alexburada.TimeTag.account.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * An authenticated account, keyed by the Google login email. Holds the role and
 * the (optionally verified) phone number. Owners do not need a phone; employees
 * and clients verify theirs via SMS.
 */
@Entity
@Table(name = "user_account")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    /** The Google account email — the unique identity of this account. */
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    /** Phone number in E.164 form (+407XXXXXXXX); null until provided. */
    @Column(length = 20)
    private String phoneNumber;

    /** Whether the phone number above has been confirmed via an SMS code. */
    @Column(nullable = false)
    private boolean phoneVerified;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
