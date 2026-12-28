package com.commerceflow.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateStockRequest(@NotNull UUID productId, @Min(0) int initialQuantity) {}
