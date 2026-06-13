package com.alexburada.TimeTag.registration.dto;

import java.util.List;

public record BulkRejectResponse(
        int totalRequested,
        int rejected,
        int skipped,
        List<BulkRejectItemResult> results
) {}
