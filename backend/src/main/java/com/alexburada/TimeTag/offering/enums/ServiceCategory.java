package com.alexburada.TimeTag.offering.enums;

/**
 * Broad category a bookable service belongs to. Clients search/filter by this across
 * businesses, while the service's free-text name carries the specific offering
 * (e.g. category HAIR + name "Men's haircut").
 *
 * <p>TimeTag is a general-purpose "appoint anything" marketplace, so the set is intentionally
 * broad (beauty, health, pets, home, etc.) rather than beauty-only. Stored as {@code EnumType.STRING},
 * so renaming a value means existing rows must be migrated (see {@code database/category-rename.sql}).
 */
public enum ServiceCategory {
    BEAUTY,
    HAIR,
    BARBER,
    NAILS,
    SKINCARE,
    MASSAGE,
    WELLNESS,
    FITNESS,
    MEDICAL,
    DENTAL,
    PET,
    HOME_SERVICES,
    AUTO,
    EDUCATION,
    LEGAL,
    OTHER;

    /**
     * Human-friendly label for UI dropdowns, derived from the enum name so the enum stays the
     * single source of truth (e.g. {@code HOME_SERVICES -> "Home services"}).
     */
    public String label() {
        String text = name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
