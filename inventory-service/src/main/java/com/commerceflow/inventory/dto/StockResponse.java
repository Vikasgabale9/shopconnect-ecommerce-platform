package com.commerceflow.inventory.dto;

import com.commerceflow.inventory.domain.StockItem;
import java.time.Instant;
import java.util.UUID;

public record StockResponse(UUID productId, int onHand, int reserved, int available,
                            Instant createdAt, Instant updatedAt) {
    public static StockResponse from(StockItem s) {
        return new StockResponse(s.getProductId(), s.getOnHand(), s.getReserved(),
                s.available(), s.getCreatedAt(), s.getUpdatedAt());
    }
}
