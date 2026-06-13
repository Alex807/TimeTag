package com.alexburada.TimeTag.registration.repository;

import com.alexburada.TimeTag.registration.entity.RegistrationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistrationTokenRepository extends JpaRepository<RegistrationToken, UUID> {

    Optional<RegistrationToken> findByTokenValue(String tokenValue);
}

