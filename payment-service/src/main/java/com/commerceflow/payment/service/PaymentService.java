package com.commerceflow.payment.service;

import com.commerceflow.payment.domain.*;
import com.commerceflow.payment.dto.PaymentResponse;
import com.commerceflow.payment.exception.PaymentNotFoundException;
import com.commerceflow.payment.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final PaymentSimulationOutcome simulationOutcome;

    public PaymentService(PaymentRepository payments,
            @Value("${commerceflow.payment.simulation.outcome:SUCCESS}") PaymentSimulationOutcome simulationOutcome) {
        this.payments = payments;
        this.simulationOutcome = simulationOutcome;
    }

    @Transactional
    public PaymentResponse processReservedOrder(UUID orderId, UUID customerId,
                                                 BigDecimal amount, String currencyCode) {
        validate(orderId, customerId, amount, currencyCode);
        var existing = payments.findByOrderId(orderId);
        if (existing.isPresent()) {
            PaymentTransaction payment = existing.get();
            if (!payment.getCustomerId().equals(customerId)
                    || payment.getAmount().compareTo(amount) != 0
                    || !payment.getCurrencyCode().equals(currencyCode)) {
                throw new IllegalStateException("Repeated payment event does not match the original order payment");
            }
            return PaymentResponse.from(payment);
        }

        PaymentStatus status = simulationOutcome == PaymentSimulationOutcome.SUCCESS
                ? PaymentStatus.SUCCEEDED : PaymentStatus.FAILED;
        String reason = status == PaymentStatus.FAILED ? "SIMULATED_PAYMENT_DECLINED" : null;
        PaymentTransaction saved = payments.save(new PaymentTransaction(
                orderId, customerId, amount, currencyCode, status, reason));
        return PaymentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getByOrderId(UUID orderId) {
        return payments.findByOrderId(orderId).map(PaymentResponse::from)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found for order " + orderId));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getById(UUID paymentId) {
        return payments.findById(paymentId).map(PaymentResponse::from)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentId));
    }

    private void validate(UUID orderId, UUID customerId, BigDecimal amount, String currencyCode) {
        if (orderId == null || customerId == null) throw new IllegalArgumentException("Order and customer IDs are required");
        if (amount == null || amount.scale() > 2 || amount.signum() <= 0 || amount.precision() > 14) {
            throw new IllegalArgumentException("Payment amount must be positive and fit precision 14, scale 2");
        }
        if (currencyCode == null || !currencyCode.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter uppercase code");
        }
    }
}
