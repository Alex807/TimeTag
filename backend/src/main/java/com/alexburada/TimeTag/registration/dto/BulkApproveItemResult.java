package com.alexburada.TimeTag.registration.dto;

import java.util.UUID;

public record BulkApproveItemResult(
        UUID registrationId,
        boolean success,
        String message
) {
    public static BulkApproveItemResult ok(UUID id) {
        return new BulkApproveItemResult(id, true, "Approved successfully");
    }

    public static BulkApproveItemResult failed(UUID id, String reason) {
        return new BulkApproveItemResult(id, false, reason);
    }
}

