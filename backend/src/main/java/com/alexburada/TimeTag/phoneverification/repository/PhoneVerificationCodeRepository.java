package com.alexburada.TimeTag.phoneverification.repository;

import com.alexburada.TimeTag.phoneverification.entity.PhoneVerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PhoneVerificationCodeRepository extends JpaRepository<PhoneVerificationCode, UUID> {

    /**
     * The employee's most recent unconsumed code — the one a submitted code is
     * checked against, and the one the resend cooldown is measured from.
     */
    Optional<PhoneVerificationCode> findFirstByAccount_IdAndConsumedFalseOrderByCreatedAtDesc(UUID accountId);

    /**
     * Removes all codes for an account, used to keep a single active code when
     * a new one is requested. Safe to hard-delete: these records carry no
     * history worth keeping.
     */
    void deleteByAccount_Id(UUID accountId);
}
