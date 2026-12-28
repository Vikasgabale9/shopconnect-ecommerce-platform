package com.commerceflow.order.dto;

import com.commerceflow.order.domain.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public record OrderResponse(UUID id, UUID customerId, OrderStatus status,
        String currencyCode, BigDecimal totalAmount, List<OrderItemResponse> items,
        Instant createdAt, Instant updatedAt) {
    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getStatus(),
                order.getCurrencyCode(), order.getTotalAmount(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getCreatedAt(), order.getUpdatedAt());
    }
}
