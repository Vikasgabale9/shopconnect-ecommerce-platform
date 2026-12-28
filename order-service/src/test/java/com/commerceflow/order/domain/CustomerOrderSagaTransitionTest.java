package com.commerceflow.order.domain;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomerOrderSagaTransitionTest {
    @Test
    void successfulPaymentAndInventoryCommitConfirmsOrder() {
        CustomerOrder order = new CustomerOrder(UUID.randomUUID(), "INR");
        order.markInventoryReserved();
        order.markConfirmed();
        order.markConfirmed();
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void paymentFailureAfterReservationEndsInPaymentFailed() {
        CustomerOrder order = new CustomerOrder(UUID.randomUUID(), "INR");
        order.markInventoryReserved();
        order.markPaymentFailed();
        assertEquals(OrderStatus.PAYMENT_FAILED, order.getStatus());
    }

    @Test
    void terminalOutcomeCanBeatInventoryReservedConsumerWithoutLosingState() {
        CustomerOrder order = new CustomerOrder(UUID.randomUUID(), "INR");
        order.markConfirmed();
        order.markInventoryReserved();
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void failedCompensationIsExplicitlyVisible() {
        CustomerOrder order = new CustomerOrder(UUID.randomUUID(), "INR");
        order.markInventoryReserved();
        order.markCompensationRequired();
        assertEquals(OrderStatus.COMPENSATION_REQUIRED, order.getStatus());
    }

    @Test
    void cannotConfirmAnOrderAlreadyRejectedByInventory() {
        CustomerOrder order = new CustomerOrder(UUID.randomUUID(), "INR");
        order.markInventoryRejected();
        assertThrows(IllegalStateException.class, order::markConfirmed);
    }
}
