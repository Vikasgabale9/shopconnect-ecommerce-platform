package com.commerceflow.inventory.dto;

import java.util.UUID;

public record OrderInventoryLine(UUID productId, int quantity) {}
