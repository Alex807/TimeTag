package com.alexburada.TimeTag.offering.repository;

import com.alexburada.TimeTag.offering.entity.Service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceRepository extends JpaRepository<Service, UUID> {

    /**
     * Active (non-soft-deleted) services for a business. The {@code Business_Id} path navigates
     * the @ManyToOne association to the business primary key.
     */
    List<Service> findByBusiness_IdAndActiveTrue(UUID businessId);

    Optional<Service> findByIdAndActiveTrue(UUID id);
}
