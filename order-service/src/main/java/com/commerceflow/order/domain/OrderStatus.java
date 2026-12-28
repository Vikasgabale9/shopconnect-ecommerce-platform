package com.commerceflow.order.domain;

public enum OrderStatus {
    PENDING,
    INVENTORY_RESERVED,
    INVENTORY_REJECTED,
    CONFIRMED,
    PAYMENT_FAILED,
    FULFILLMENT_FAILED,
    COMPENSATION_REQUIRED,
    CANCELLED
}
