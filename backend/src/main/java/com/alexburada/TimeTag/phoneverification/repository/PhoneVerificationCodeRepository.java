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
    Optional<PhoneVerificationCode> findFirstByEmployee_IdAndConsumedFalseOrderByCreatedAtDesc(UUID employeeId);
}
