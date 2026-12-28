package com.commerceflow.inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.commerceflow.inventory.domain.*;
import com.commerceflow.inventory.repository.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class InventorySagaOperationsTest {
    @Test
    void commitsAllReservationsAndReplayIsIdempotent() {
        UUID orderId = UUID.randomUUID();
        UUID productA = UUID.randomUUID();
        UUID productB = UUID.randomUUID();
        StockItem stockA = stockWithReservation(productA, 8, 2);
        StockItem stockB = stockWithReservation(productB, 5, 1);
        StockReservation reservationA = reservation(productA, orderId, 2);
        StockReservation reservationB = reservation(productB, orderId, 1);
        StockReservationRepository reservations = mock(StockReservationRepository.class);
        StockItemRepository stocks = mock(StockItemRepository.class);
        when(reservations.findByOrderIdForUpdate(orderId)).thenReturn(List.of(reservationA, reservationB));
        when(stocks.findByProductIdForUpdate(productA)).thenReturn(Optional.of(stockA));
        when(stocks.findByProductIdForUpdate(productB)).thenReturn(Optional.of(stockB));

        InventoryService service = new InventoryService(stocks, reservations);
        service.commitOrderReservations(orderId);
        assertEquals(ReservationStatus.COMMITTED, reservationA.getStatus());
        assertEquals(ReservationStatus.COMMITTED, reservationB.getStatus());
        assertEquals(6, stockA.getOnHand());
        assertEquals(4, stockB.getOnHand());
        assertEquals(0, stockA.getReserved());
        assertEquals(0, stockB.getReserved());
        service.commitOrderReservations(orderId);
        verify(stocks, times(1)).findByProductIdForUpdate(productA);
    }

    @Test
    void releasesAllReservationsAndReplayIsIdempotent() {
        UUID orderId = UUID.randomUUID();
        UUID product = UUID.randomUUID();
        StockItem stock = stockWithReservation(product, 10, 3);
        StockReservation reservation = reservation(product, orderId, 3);
        StockReservationRepository reservations = mock(StockReservationRepository.class);
        StockItemRepository stocks = mock(StockItemRepository.class);
        when(reservations.findByOrderIdForUpdate(orderId)).thenReturn(List.of(reservation));
        when(stocks.findByProductIdForUpdate(product)).thenReturn(Optional.of(stock));

        InventoryService service = new InventoryService(stocks, reservations);
        service.releaseOrderReservations(orderId);
        assertEquals(ReservationStatus.RELEASED, reservation.getStatus());
        assertEquals(0, stock.getReserved());
        assertEquals(10, stock.getOnHand());
        service.releaseOrderReservations(orderId);
        verify(stocks, times(1)).findByProductIdForUpdate(product);
    }

    @Test
    void commitRejectsExpiredReservationWithoutPartiallyCommitting() {
        UUID orderId = UUID.randomUUID();
        UUID product = UUID.randomUUID();
        StockItem stock = stockWithReservation(product, 10, 2);
        StockReservation expired = new StockReservation(product, orderId, 2, "expired-key", Instant.now().minusSeconds(1));
        StockReservationRepository reservations = mock(StockReservationRepository.class);
        StockItemRepository stocks = mock(StockItemRepository.class);
        when(reservations.findByOrderIdForUpdate(orderId)).thenReturn(List.of(expired));
        InventoryService service = new InventoryService(stocks, reservations);
        assertThrows(IllegalStateException.class, () -> service.commitOrderReservations(orderId));
        assertEquals(ReservationStatus.RESERVED, expired.getStatus());
        assertEquals(2, stock.getReserved());
        verifyNoInteractions(stocks);
    }

    private StockItem stockWithReservation(UUID productId, int onHand, int reserved) {
        StockItem stock = new StockItem(productId, onHand);
        stock.reserve(reserved);
        return stock;
    }

    private StockReservation reservation(UUID productId, UUID orderId, int quantity) {
        return new StockReservation(productId, orderId, quantity, UUID.randomUUID().toString(), Instant.now().plusSeconds(900));
    }
}
