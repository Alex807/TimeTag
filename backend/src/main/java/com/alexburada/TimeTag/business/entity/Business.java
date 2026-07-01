package com.alexburada.TimeTag.business.entity;

import  com.alexburada.TimeTag.business.enums.BusinessCategory;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "business")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    // ── Identity ─────────────────────────────────────────────────────────────

    @Column(nullable = false, length = 150)
    private String businessName;

    /**
     * Official name for contracts/invoices. Nullable when identical to businessName.
     */
    @Column(length = 150)
    private String legalName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private BusinessCategory businessCategory;

    // ── Media & Web ───────────────────────────────────────────────────────────

    @Column(length = 512)
    private String businessLogo;

    @Column(length = 512)
    private String websiteUrl;

    // ── Contact ───────────────────────────────────────────────────────────────

    @Column(nullable = false, unique = true, length = 254)
    private String primaryEmail;

    @Column(nullable = false, length = 30)
    private String primaryPhoneNumber;

    // ── Location ──────────────────────────────────────────────────────────────

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "streetName",  column = @Column(name = "address_street",   nullable = false)),
            @AttributeOverride(name = "streetNumber",  column = @Column(name = "address_number",   nullable = false)),
            @AttributeOverride(name = "city",    column = @Column(name = "address_city",     nullable = false)),
            @AttributeOverride(name = "zipCode", column = @Column(name = "address_zip_code")),
            @AttributeOverride(name = "district", column = @Column(name = "address_district",  nullable = false))
    })
    private Address physicalAddress;

    /**
     * Geocoded location (WGS84), resolved from the address at registration/update via OpenStreetMap.
     * Nullable — geocoding is best-effort, so a business may have an address but no coordinates (in
     * which case the client map simply isn't shown).
     */
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "latitude",  column = @Column(name = "location_latitude")),
            @AttributeOverride(name = "longitude", column = @Column(name = "location_longitude"))
    })
    private Coordinates coordinates;

    // ── Audit ─────────────────────────────────────────────────────────────────

    /**
     * Google email of the account that registered this business.
     */
    @Column(nullable = false, length = 254)
    private String ownerEmail;

    /**
     * Soft-delete flag: a business owns booking history, so "delete" flips this to false (cascading
     * to its employees) and queries filter on active = true instead of removing the row. The DB column
     * default backfills existing rows to true under ddl-auto.
     */
    @Column(nullable = false, columnDefinition = "boolean not null default true")
    @Builder.Default
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
