package com.alexburada.TimeTag.account.repository;

import com.alexburada.TimeTag.account.entity.UserAccount;
import com.alexburada.TimeTag.account.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    /** Count of accounts with a given role (admin dashboard). */
    long countByRole(UserRole role);
}
