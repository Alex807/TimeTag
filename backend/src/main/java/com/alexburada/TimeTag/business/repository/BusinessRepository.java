package com.alexburada.TimeTag.business.repository;

import com.alexburada.TimeTag.business.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BusinessRepository extends JpaRepository<Business, UUID> {

    boolean existsByPrimaryEmail(String primaryEmail);

    boolean existsByOwnerEmailIgnoreCase(String ownerEmail);

    List<Business> findByOwnerEmail(String ownerEmail);
}
