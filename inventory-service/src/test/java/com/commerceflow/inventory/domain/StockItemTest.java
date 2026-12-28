package com.commerceflow.inventory.domain;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class StockItemTest {
    @Test
    void reserveCommitAndReleaseMaintainAvailableStock() {
        StockItem stock = new StockItem(UUID.randomUUID(), 10);
        stock.reserve(4);
        assertEquals(6, stock.available());
        stock.release(1);
        assertEquals(7, stock.available());
        stock.commit(2);
        assertEquals(8, stock.getOnHand());
        assertEquals(1, stock.getReserved());
        assertEquals(7, stock.available());
    }

    @Test
    void cannotReserveMoreThanAvailable() {
        StockItem stock = new StockItem(UUID.randomUUID(), 3);
        assertThrows(IllegalStateException.class, () -> stock.reserve(4));
        assertEquals(3, stock.available());
        assertEquals(0, stock.getReserved());
    }

    @Test
    void cannotReduceOnHandBelowReservedQuantity() {
        StockItem stock = new StockItem(UUID.randomUUID(), 8);
        stock.reserve(5);
        assertThrows(IllegalArgumentException.class, () -> stock.adjust(-4));
        assertEquals(8, stock.getOnHand());
        assertEquals(5, stock.getReserved());
    }

    @Test
    void rejectsZeroOrNegativeReservation() {
        StockItem stock = new StockItem(UUID.randomUUID(), 10);
        assertThrows(IllegalArgumentException.class, () -> stock.reserve(0));
        assertThrows(IllegalArgumentException.class, () -> stock.reserve(-1));
    }
}
