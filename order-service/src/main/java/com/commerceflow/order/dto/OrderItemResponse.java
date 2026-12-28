package com.commerceflow.order.dto;

import com.commerceflow.order.domain.OrderItem;
import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(UUID id, UUID productId, String sku, String productName,
        BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getId(), item.getProductId(),
                item.getProductSkuSnapshot(), item.getProductNameSnapshot(),
                item.getUnitPriceSnapshot(), item.getQuantity(), item.getLineTotal());
    }
}
