package com.alexburada.TimeTag.location.model;

/**
 * A Romanian locality loaded from the static GeoNames dataset:
 * <ul>
 *   <li>{@code name} — display name with diacritics (e.g. "Iași")</li>
 *   <li>{@code asciiName} — de-accented name used for diacritic-insensitive matching ("Iasi")</li>
 *   <li>{@code county} — the județ the locality belongs to (e.g. "Timiș"); blank if not recorded.
 *       Lets a city search widen to its county when the city has no businesses.</li>
 *   <li>{@code population} — used to rank matches (most populous first)</li>
 * </ul>
 */
public record Locality(String name, String asciiName, String county, long population) {}
