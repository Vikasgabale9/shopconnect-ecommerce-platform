package com.commerceflow.inventory.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record ReserveStockRequest(
    @NotNull UUID productId,
    UUID orderId,
    @Min(1) int quantity,
    @NotBlank @Size(max = 120) String idempotencyKey,
    @Min(1) @Max(1440) Integer expiryMinutes
) {}
