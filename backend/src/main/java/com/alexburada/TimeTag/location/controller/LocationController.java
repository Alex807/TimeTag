package com.alexburada.TimeTag.location.controller;

import com.alexburada.TimeTag.location.dto.LocationResponse;
import com.alexburada.TimeTag.location.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public locality autocomplete for the client search bar. Backed by a static GeoNames Romania
 * dataset loaded in-memory (no third-party API, no API key). Returns up to 10 matching
 * localities, most populous first.
 */
@RestController
@RequestMapping("/api/v1/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    @GetMapping
    public ResponseEntity<List<LocationResponse>> search(@RequestParam(required = false) String q) {
        List<LocationResponse> matches = locationService.search(q).stream()
                .map(LocationResponse::new)
                .toList();
        return ResponseEntity.ok(matches);
    }
}
