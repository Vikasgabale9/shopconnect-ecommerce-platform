package com.commerceflow.order.catalogue;

import java.math.BigDecimal;
import java.util.UUID;

public record CatalogueProduct(
        UUID id,
        String sku,
        String name,
        BigDecimal price,
        String status,
        UUID categoryId,
        String categoryName
) {}
