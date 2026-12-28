package com.commerceflow.inventory.dto;

import com.commerceflow.inventory.domain.*;
import java.time.Instant;
import java.util.UUID;

public record ReservationResponse(UUID id, UUID productId, UUID orderId, int quantity,
        String idempotencyKey, ReservationStatus status, Instant expiresAt,
        Instant createdAt, Instant updatedAt) {
    public static ReservationResponse from(StockReservation r) {
        return new ReservationResponse(r.getId(), r.getProductId(), r.getOrderId(),
                r.getQuantity(), r.getIdempotencyKey(), r.getStatus(), r.getExpiresAt(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
