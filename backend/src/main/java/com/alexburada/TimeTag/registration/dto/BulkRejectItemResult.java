package com.alexburada.TimeTag.registration.dto;

import java.util.UUID;

public record BulkRejectItemResult(
        UUID registrationId,
        boolean success,
        String message
) {
    public static BulkRejectItemResult ok(UUID id) {
        return new BulkRejectItemResult(id, true, "Rejected successfully");
    }

    public static BulkRejectItemResult failed(UUID id, String reason) {
        return new BulkRejectItemResult(id, false, reason);
    }
}
