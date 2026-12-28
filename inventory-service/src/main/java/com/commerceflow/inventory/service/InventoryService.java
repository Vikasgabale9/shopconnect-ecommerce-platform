package com.commerceflow.inventory.service;

import com.commerceflow.inventory.domain.*;
import com.commerceflow.inventory.dto.*;
import com.commerceflow.inventory.exception.InventoryNotFoundException;
import com.commerceflow.inventory.repository.*;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InventoryService {
    private final StockItemRepository stocks;
    private final StockReservationRepository reservations;

    public InventoryService(StockItemRepository stocks, StockReservationRepository reservations) {
        this.stocks = stocks;
        this.reservations = reservations;
    }

    public StockResponse createStock(CreateStockRequest request) {
        if (stocks.existsById(request.productId())) {
            throw new IllegalStateException("Stock record already exists for this product");
        }
        return StockResponse.from(stocks.save(new StockItem(request.productId(), request.initialQuantity())));
    }

    @Transactional(readOnly = true)
    public StockResponse getStock(UUID productId) {
        StockItem stock = stocks.findById(productId)
                .orElseThrow(() -> new InventoryNotFoundException("Stock record not found"));
        return StockResponse.from(stock);
    }

    public StockResponse adjustStock(UUID productId, int delta) {
        StockItem stock = stocks.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new InventoryNotFoundException("Stock record not found"));
        stock.adjust(delta);
        return StockResponse.from(stock);
    }

    public ReservationResponse reserve(ReserveStockRequest request) {
        Optional<StockReservation> prior = reservations.findByIdempotencyKey(request.idempotencyKey());
        if (prior.isPresent()) {
            StockReservation existing = prior.get();
            if (!existing.getProductId().equals(request.productId())
                    || existing.getQuantity() != request.quantity()
                    || !Objects.equals(existing.getOrderId(), request.orderId())) {
                throw new IllegalStateException("Idempotency key was already used with different reservation data");
            }
            return ReservationResponse.from(existing);
        }

        StockItem stock = stocks.findByProductIdForUpdate(request.productId())
                .orElseThrow(() -> new InventoryNotFoundException("Stock record not found"));
        stock.reserve(request.quantity());

        int expiryMinutes = request.expiryMinutes() == null ? 15 : request.expiryMinutes();
        StockReservation reservation = new StockReservation(
                request.productId(), request.orderId(), request.quantity(),
                request.idempotencyKey(), Instant.now().plusSeconds(expiryMinutes * 60L));
        return ReservationResponse.from(reservations.save(reservation));
    }


    /**
     * Reserves every distinct product for one order in a single local transaction.
     * Product stock rows are locked in stable UUID order to reduce deadlock risk.
     */
    public List<ReservationResponse> reserveOrderInventory(UUID orderId, List<OrderInventoryLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one inventory line");
        }

        Map<UUID, Integer> demand = new TreeMap<>();
        for (OrderInventoryLine line : lines) {
            if (line.productId() == null || line.quantity() <= 0) {
                throw new IllegalArgumentException("Each inventory line requires a product and positive quantity");
            }
            demand.merge(line.productId(), line.quantity(), Math::addExact);
        }

        // Check idempotency before availability: an earlier successful reservation
        // already reduced available stock and must be returned, not reserved twice.
        List<ReservationResponse> priorResponses = new ArrayList<>();
        int priorCount = 0;
        for (Map.Entry<UUID, Integer> entry : demand.entrySet()) {
            String key = "order:" + orderId + ":product:" + entry.getKey();
            Optional<StockReservation> prior = reservations.findByIdempotencyKey(key);
            if (prior.isPresent()) {
                StockReservation existing = prior.get();
                if (!Objects.equals(existing.getOrderId(), orderId)
                        || !existing.getProductId().equals(entry.getKey())
                        || existing.getQuantity() != entry.getValue()) {
                    throw new IllegalStateException("Existing reservation does not match order demand");
                }
                if (existing.getStatus() != ReservationStatus.RESERVED) {
                    throw new IllegalStateException("Existing reservation is no longer active: " + existing.getStatus());
                }
                priorCount++;
                priorResponses.add(ReservationResponse.from(existing));
            }
        }
        if (priorCount == demand.size()) {
            return priorResponses;
        }
        if (priorCount > 0) {
            throw new IllegalStateException("Order has an incomplete set of inventory reservations");
        }

        // Lock all stock rows in stable UUID order, then validate all demand before mutation.
        Map<UUID, StockItem> lockedStocks = new LinkedHashMap<>();
        for (UUID productId : demand.keySet()) {
            StockItem stock = stocks.findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new InventoryNotFoundException("Stock record not found for product " + productId));
            lockedStocks.put(productId, stock);
        }
        for (Map.Entry<UUID, Integer> entry : demand.entrySet()) {
            if (lockedStocks.get(entry.getKey()).available() < entry.getValue()) {
                throw new IllegalStateException("Insufficient available stock for product " + entry.getKey());
            }
        }

        List<ReservationResponse> result = new ArrayList<>();
        for (Map.Entry<UUID, Integer> entry : demand.entrySet()) {
            String key = "order:" + orderId + ":product:" + entry.getKey();
            StockItem stock = lockedStocks.get(entry.getKey());
            stock.reserve(entry.getValue());
            StockReservation reservation = new StockReservation(entry.getKey(), orderId,
                    entry.getValue(), key, Instant.now().plusSeconds(15 * 60L));
            result.add(ReservationResponse.from(reservations.save(reservation)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ReservationResponse getReservation(UUID id) {
        StockReservation reservation = reservations.findById(id)
                .orElseThrow(() -> new InventoryNotFoundException("Reservation not found"));
        return ReservationResponse.from(reservation);
    }

    public ReservationResponse commit(UUID id) {
        StockReservation reservation = reservations.findByIdForUpdate(id)
                .orElseThrow(() -> new InventoryNotFoundException("Reservation not found"));
        if (reservation.getStatus() == ReservationStatus.COMMITTED) {
            return ReservationResponse.from(reservation);
        }
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Only a reserved reservation can be committed");
        }
        if (!reservation.getExpiresAt().isAfter(Instant.now())) {
            // Return normally so the expiry transition and stock release commit.
            expireOne(reservation);
            return ReservationResponse.from(reservation);
        }
        StockItem stock = stocks.findByProductIdForUpdate(reservation.getProductId())
                .orElseThrow(() -> new InventoryNotFoundException("Stock record not found"));
        stock.commit(reservation.getQuantity());
        reservation.markCommitted();
        return ReservationResponse.from(reservation);
    }

    public ReservationResponse release(UUID id) {
        StockReservation reservation = reservations.findByIdForUpdate(id)
                .orElseThrow(() -> new InventoryNotFoundException("Reservation not found"));
        if (reservation.getStatus() == ReservationStatus.RELEASED
                || reservation.getStatus() == ReservationStatus.EXPIRED) {
            return ReservationResponse.from(reservation);
        }
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Only a reserved reservation can be released");
        }
        StockItem stock = stocks.findByProductIdForUpdate(reservation.getProductId())
                .orElseThrow(() -> new InventoryNotFoundException("Stock record not found"));
        stock.release(reservation.getQuantity());
        reservation.markReleased();
        return ReservationResponse.from(reservation);
    }

    /** Commits every active reservation for an order as one local transaction. */
    public List<ReservationResponse> commitOrderReservations(UUID orderId) {
        List<StockReservation> orderReservations = reservations.findByOrderIdForUpdate(orderId);
        if (orderReservations.isEmpty()) throw new InventoryNotFoundException("No reservations found for order " + orderId);
        boolean allCommitted = orderReservations.stream().allMatch(r -> r.getStatus() == ReservationStatus.COMMITTED);
        if (allCommitted) return orderReservations.stream().map(ReservationResponse::from).toList();
        if (orderReservations.stream().anyMatch(r -> r.getStatus() != ReservationStatus.RESERVED
                || !r.getExpiresAt().isAfter(Instant.now()))) {
            throw new IllegalStateException("One or more order reservations are no longer active; inventory cannot be committed");
        }
        Map<UUID, StockItem> lockedStocks = new TreeMap<>();
        for (StockReservation reservation : orderReservations) {
            lockedStocks.computeIfAbsent(reservation.getProductId(), productId -> stocks.findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new InventoryNotFoundException("Stock record not found for product " + productId)));
        }
        for (StockReservation reservation : orderReservations) {
            lockedStocks.get(reservation.getProductId()).commit(reservation.getQuantity());
            reservation.markCommitted();
        }
        return orderReservations.stream().map(ReservationResponse::from).toList();
    }

    /** Releases every active reservation for a failed payment as one local transaction. */
    public List<ReservationResponse> releaseOrderReservations(UUID orderId) {
        List<StockReservation> orderReservations = reservations.findByOrderIdForUpdate(orderId);
        if (orderReservations.isEmpty()) throw new InventoryNotFoundException("No reservations found for order " + orderId);
        if (orderReservations.stream().anyMatch(r -> r.getStatus() == ReservationStatus.COMMITTED)) {
            throw new IllegalStateException("Committed inventory cannot be released by payment-failure compensation");
        }
        List<StockReservation> active = orderReservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.RESERVED).toList();
        if (active.isEmpty()) return orderReservations.stream().map(ReservationResponse::from).toList();
        Map<UUID, StockItem> lockedStocks = new TreeMap<>();
        for (StockReservation reservation : active) {
            lockedStocks.computeIfAbsent(reservation.getProductId(), productId -> stocks.findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new InventoryNotFoundException("Stock record not found for product " + productId)));
        }
        for (StockReservation reservation : active) {
            lockedStocks.get(reservation.getProductId()).release(reservation.getQuantity());
            reservation.markReleased();
        }
        return orderReservations.stream().map(ReservationResponse::from).toList();
    }

    public int expireDueReservations() {
        List<StockReservation> due = reservations.findExpiredForUpdate(ReservationStatus.RESERVED, Instant.now());
        int expired = 0;
        for (StockReservation reservation : due) {
            expireOne(reservation);
            expired++;
        }
        return expired;
    }

    private void expireOne(StockReservation reservation) {
        StockItem stock = stocks.findByProductIdForUpdate(reservation.getProductId())
                .orElseThrow(() -> new InventoryNotFoundException("Stock record not found"));
        stock.release(reservation.getQuantity());
        reservation.markExpired();
    }
}
