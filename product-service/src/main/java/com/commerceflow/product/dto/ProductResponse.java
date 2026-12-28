
package com.commerceflow.product.dto;

import com.commerceflow.product.domain.Product;
import com.commerceflow.product.domain.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
    UUID id,
    String sku,
    String name,
    String description,
    BigDecimal price,
    ProductStatus status,
    UUID categoryId,
    String categoryName,
    String imageUrl,
    Instant createdAt,
    Instant updatedAt
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(
            p.getId(),
            p.getSku(),
            p.getName(),
            p.getDescription(),
            p.getPrice(),
            p.getStatus(),
            p.getCategory().getId(),
            p.getCategory().getName(),
            p.getImageUrl(),
            p.getCreatedAt(),
            p.getUpdatedAt()
        );
    }
}
