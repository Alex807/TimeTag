package com.alexburada.TimeTag.offering.repository;

import com.alexburada.TimeTag.offering.entity.Service;
import com.alexburada.TimeTag.offering.enums.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    /**
     * Client service search: active services optionally filtered by category and/or a name
     * substring (case-insensitive). The business is join-fetched so results can be grouped by it
     * without an N+1 query; ordered by business name for a stable result.
     */
    @Query("""
            select s from Service s
            join fetch s.business b
            where s.active = true
              and (:category is null or s.category = :category)
              and (:q is null or lower(s.name) like lower(concat('%', :q, '%')))
            order by b.businessName asc
            """)
    List<Service> searchActiveServices(@Param("q") String q, @Param("category") ServiceCategory category);
}
