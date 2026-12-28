
package com.commerceflow.product.dto;

import com.commerceflow.product.domain.ProductStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductUpdateRequest(
    @NotBlank @Size(max = 160) String name,
    @Size(max = 2000) String description,
    @NotNull @DecimalMin(value = "0.01")
    @Digits(integer = 10, fraction = 2) BigDecimal price,
    @NotNull UUID categoryId,
    @NotNull ProductStatus status,
    @Size(max = 2048) String imageUrl
) {}
