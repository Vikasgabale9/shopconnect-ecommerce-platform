package com.commerceflow.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record AdjustStockRequest(@NotNull Integer delta) {}
