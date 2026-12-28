package com.commerceflow.product.dto;

import com.commerceflow.product.domain.Category;
import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, String slug, String description,
                               boolean active, Instant createdAt, Instant updatedAt) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getDescription(),
                c.isActive(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
