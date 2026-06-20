package com.alexburada.TimeTag.offering.dto;

/**
 * A selectable service category for the client search bar: the enum value (sent back when
 * searching) plus a human-friendly label to display (e.g. {@code {"HOME_SERVICES", "Home services"}}).
 */
public record CategoryResponse(String value, String label) {}
