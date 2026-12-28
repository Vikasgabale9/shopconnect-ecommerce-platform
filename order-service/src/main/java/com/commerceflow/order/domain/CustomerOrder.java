package com.commerceflow.order.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "customer_orders", indexes = {
        @Index(name = "idx_customer_orders_status", columnList = "status"),
        @Index(name = "idx_customer_orders_created_at", columnList = "created_at")
})
public class CustomerOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrderStatus status;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerOrder() {}

    public CustomerOrder(UUID customerId, String currencyCode) {
        this.customerId = customerId;
        this.currencyCode = currencyCode;
        this.status = OrderStatus.PENDING;
        this.totalAmount = BigDecimal.ZERO.setScale(2);
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void addItem(OrderItem item) {
        item.attachTo(this);
        items.add(item);
        totalAmount = totalAmount.add(item.getLineTotal());
        updatedAt = Instant.now();
    }

    public void markInventoryReserved() {
        if (status == OrderStatus.INVENTORY_RESERVED || status == OrderStatus.CONFIRMED
                || status == OrderStatus.PAYMENT_FAILED || status == OrderStatus.FULFILLMENT_FAILED
                || status == OrderStatus.COMPENSATION_REQUIRED) return;
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Order cannot transition to INVENTORY_RESERVED from " + status);
        }
        status = OrderStatus.INVENTORY_RESERVED;
        updatedAt = Instant.now();
    }

    public void markInventoryRejected() {
        if (status == OrderStatus.INVENTORY_REJECTED) return;
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Order cannot transition to INVENTORY_REJECTED from " + status);
        }
        status = OrderStatus.INVENTORY_REJECTED;
        updatedAt = Instant.now();
    }


    public void markConfirmed() {
        if (status == OrderStatus.CONFIRMED) return;
        requireInventoryOrPending("CONFIRMED");
        status = OrderStatus.CONFIRMED;
        updatedAt = Instant.now();
    }

    public void markPaymentFailed() {
        if (status == OrderStatus.PAYMENT_FAILED) return;
        requireInventoryOrPending("PAYMENT_FAILED");
        status = OrderStatus.PAYMENT_FAILED;
        updatedAt = Instant.now();
    }

    public void markFulfillmentFailed() {
        if (status == OrderStatus.FULFILLMENT_FAILED) return;
        requireInventoryOrPending("FULFILLMENT_FAILED");
        status = OrderStatus.FULFILLMENT_FAILED;
        updatedAt = Instant.now();
    }

    public void markCompensationRequired() {
        if (status == OrderStatus.COMPENSATION_REQUIRED) return;
        requireInventoryOrPending("COMPENSATION_REQUIRED");
        status = OrderStatus.COMPENSATION_REQUIRED;
        updatedAt = Instant.now();
    }

    private void requireInventoryOrPending(String target) {
        if (status != OrderStatus.PENDING && status != OrderStatus.INVENTORY_RESERVED) {
            throw new IllegalStateException("Order cannot transition to " + target + " from " + status);
        }
    }

    public void cancel() {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Only a pending order can be cancelled");
        }
        status = OrderStatus.CANCELLED;
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public OrderStatus getStatus() { return status; }
    public String getCurrencyCode() { return currencyCode; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
