package com.alexburada.TimeTag.location.service;

import java.util.List;
import java.util.Optional;

public interface LocationService {

    /**
     * Autocomplete Romanian localities for the given (partial) query. Matching is
     * diacritic-insensitive; results are ranked by population (most populous first), prefix
     * matches before other substring matches, and capped at a small limit. A blank/null query
     * returns an empty list.
     */
    List<String> search(String query);

    /**
     * The county (județ) of a locality, matched by name (diacritic-insensitive). Empty when the city
     * is not in the dataset or has no county recorded. Used to widen a city search to its county.
     */
    Optional<String> countyOf(String cityName);
}
