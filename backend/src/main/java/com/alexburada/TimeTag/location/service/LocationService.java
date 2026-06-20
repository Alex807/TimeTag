package com.alexburada.TimeTag.location.service;

import java.util.List;

public interface LocationService {

    /**
     * Autocomplete Romanian localities for the given (partial) query. Matching is
     * diacritic-insensitive; results are ranked by population (most populous first), prefix
     * matches before other substring matches, and capped at a small limit. A blank/null query
     * returns an empty list.
     */
    List<String> search(String query);
}
