package com.alexburada.TimeTag.registration.dto;

import java.util.List;

public record BulkApproveResponse(
        int totalRequested,
        int approved,
        int skipped,
        List<BulkApproveItemResult> results
) {}

