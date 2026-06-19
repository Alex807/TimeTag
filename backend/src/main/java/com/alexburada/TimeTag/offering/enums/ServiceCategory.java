package com.alexburada.TimeTag.offering.enums;

/**
 * Broad category a bookable service belongs to. Clients search/filter by this across
 * businesses, while the service's free-text name carries the specific offering
 * (e.g. category HAIR + name "Men's haircut").
 */
public enum ServiceCategory {
    HAIR,
    NAILS,
    MASSAGE,
    MEDICAL_CONSULT,
    DENTAL,
    FITNESS_SESSION,
    LEGAL_CONSULT,
    OTHER
}
