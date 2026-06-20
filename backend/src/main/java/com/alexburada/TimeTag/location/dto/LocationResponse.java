package com.alexburada.TimeTag.location.dto;

/**
 * One locality suggestion returned by the autocomplete endpoint. Name-only is enough: the
 * search filters businesses by an exact (case-insensitive) city-name match.
 */
public record LocationResponse(String name) {}
