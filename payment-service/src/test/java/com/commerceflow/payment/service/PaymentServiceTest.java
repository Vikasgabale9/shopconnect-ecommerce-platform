package com.commerceflow.payment.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.commerceflow.payment.domain.PaymentStatus;
import com.commerceflow.payment.domain.PaymentTransaction;
import com.commerceflow.payment.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock PaymentRepository payments;
    private UUID orderId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        customerId = UUID.randomUUID();
    }

    @Test
    void persistsSuccessfulSimulation() {
        when(payments.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(payments.save(any(PaymentTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new PaymentService(payments, PaymentSimulationOutcome.SUCCESS);

        var result = service.processReservedOrder(orderId, customerId, new BigDecimal("125.50"), "INR");

        assertEquals(PaymentStatus.SUCCEEDED, result.status());
        assertEquals(new BigDecimal("125.50"), result.amount());
        assertEquals("INR", result.currencyCode());
        verify(payments).save(any(PaymentTransaction.class));
    }

    @Test
    void persistsFailedSimulationWithReason() {
        when(payments.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(payments.save(any(PaymentTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new PaymentService(payments, PaymentSimulationOutcome.FAILURE);

        var result = service.processReservedOrder(orderId, customerId, new BigDecimal("40.00"), "INR");

        assertEquals(PaymentStatus.FAILED, result.status());
        assertEquals("SIMULATED_PAYMENT_DECLINED", result.failureReason());
    }

    @Test
    void reusesExistingPaymentForMatchingReplay() {
        var existing = new PaymentTransaction(orderId, customerId, new BigDecimal("125.50"),
                "INR", PaymentStatus.SUCCEEDED, null);
        when(payments.findByOrderId(orderId)).thenReturn(Optional.of(existing));
        var service = new PaymentService(payments, PaymentSimulationOutcome.FAILURE);

        var result = service.processReservedOrder(orderId, customerId, new BigDecimal("125.50"), "INR");

        assertEquals(PaymentStatus.SUCCEEDED, result.status());
        verify(payments, never()).save(any(PaymentTransaction.class));
    }

    @Test
    void rejectsReplayWithDifferentAmount() {
        var existing = new PaymentTransaction(orderId, customerId, new BigDecimal("125.50"),
                "INR", PaymentStatus.SUCCEEDED, null);
        when(payments.findByOrderId(orderId)).thenReturn(Optional.of(existing));
        var service = new PaymentService(payments, PaymentSimulationOutcome.SUCCESS);

        assertThrows(IllegalStateException.class, () -> service.processReservedOrder(
                orderId, customerId, new BigDecimal("126.00"), "INR"));
        verify(payments, never()).save(any(PaymentTransaction.class));
    }

    @Test
    void rejectsInvalidPaymentAmount() {
        var service = new PaymentService(payments, PaymentSimulationOutcome.SUCCESS);
        assertThrows(IllegalArgumentException.class, () -> service.processReservedOrder(
                orderId, customerId, new BigDecimal("0.00"), "INR"));
        verifyNoInteractions(payments);
    }
}
