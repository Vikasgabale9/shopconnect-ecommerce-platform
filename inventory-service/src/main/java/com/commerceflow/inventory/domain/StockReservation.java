package com.commerceflow.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_reservations",
       uniqueConstraints = @UniqueConstraint(name = "uk_reservation_idempotency_key", columnNames = "idempotency_key"),
       indexes = {@Index(name = "idx_reservation_status_expiry", columnList = "status,expires_at"),
                  @Index(name = "idx_reservation_product", columnList = "product_id")})
public class StockReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "idempotency_key", nullable = false, length = 120)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StockReservation() {}

    public StockReservation(UUID productId, UUID orderId, int quantity,
                            String idempotencyKey, Instant expiresAt) {
        this.productId = productId;
        this.orderId = orderId;
        this.quantity = quantity;
        this.idempotencyKey = idempotencyKey;
        this.status = ReservationStatus.RESERVED;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void markCommitted() { transition(ReservationStatus.COMMITTED); }
    public void markReleased() { transition(ReservationStatus.RELEASED); }
    public void markExpired() { transition(ReservationStatus.EXPIRED); }

    private void transition(ReservationStatus target) {
        if (status == target) return;
        if (status != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Reservation is already in a terminal state: " + status);
        }
        status = target;
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public UUID getOrderId() { return orderId; }
    public int getQuantity() { return quantity; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public ReservationStatus getStatus() { return status; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
