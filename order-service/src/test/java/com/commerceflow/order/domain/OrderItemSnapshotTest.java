package com.commerceflow.order.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class OrderItemSnapshotTest {
    @Test
    void orderCapturesPurchaseTimeProductDetailsAndCalculatesTotal() {
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        CustomerOrder order = new CustomerOrder(customerId, "INR");
        OrderItem item = new OrderItem(productId, "SKU-01", "Keyboard",
                new BigDecimal("799.50"), 2);

        order.addItem(item);

        assertEquals(new BigDecimal("1599.00"), order.getTotalAmount());
        assertEquals(1, order.getItems().size());
        assertEquals("SKU-01", order.getItems().get(0).getProductSkuSnapshot());
        assertEquals("Keyboard", order.getItems().get(0).getProductNameSnapshot());
        assertEquals(new BigDecimal("799.50"), order.getItems().get(0).getUnitPriceSnapshot());
    }

    @Test
    void itemCollectionCannotBeMutatedExternally() {
        CustomerOrder order = new CustomerOrder(UUID.randomUUID(), "INR");
        assertThrows(UnsupportedOperationException.class,
                () -> order.getItems().add(new OrderItem(UUID.randomUUID(), "SKU", "Item",
                        new BigDecimal("1.00"), 1)));
    }
}
