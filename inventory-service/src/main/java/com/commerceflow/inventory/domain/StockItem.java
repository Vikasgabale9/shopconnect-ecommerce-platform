package com.commerceflow.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_items")
public class StockItem {
    @Id
    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "on_hand", nullable = false)
    private int onHand;

    @Column(nullable = false)
    private int reserved;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StockItem() {}

    public StockItem(UUID productId, int initialQuantity) {
        this.productId = productId;
        this.onHand = initialQuantity;
        this.reserved = 0;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public int available() { return onHand - reserved; }

    public void adjust(int delta) {
        int next = Math.addExact(onHand, delta);
        if (next < reserved) {
            throw new IllegalArgumentException("On-hand quantity cannot be lower than reserved quantity");
        }
        if (next < 0) throw new IllegalArgumentException("On-hand quantity cannot be negative");
        this.onHand = next;
        this.updatedAt = Instant.now();
    }

    public void reserve(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");
        if (available() < quantity) throw new IllegalStateException("Insufficient available stock");
        this.reserved = Math.addExact(this.reserved, quantity);
        this.updatedAt = Instant.now();
    }

    public void commit(int quantity) {
        if (quantity <= 0 || reserved < quantity || onHand < quantity) {
            throw new IllegalStateException("Stock reservation cannot be committed");
        }
        reserved -= quantity;
        onHand -= quantity;
        updatedAt = Instant.now();
    }

    public void release(int quantity) {
        if (quantity <= 0 || reserved < quantity) {
            throw new IllegalStateException("Reserved quantity is inconsistent");
        }
        reserved -= quantity;
        updatedAt = Instant.now();
    }

    public UUID getProductId() { return productId; }
    public int getOnHand() { return onHand; }
    public int getReserved() { return reserved; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
