package com.commerceflow.payment.dto;

import com.commerceflow.payment.domain.PaymentStatus;
import com.commerceflow.payment.domain.PaymentTransaction;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(UUID id, UUID orderId, UUID customerId, BigDecimal amount,
        String currencyCode, PaymentStatus status, String providerReference,
        String failureReason, Instant createdAt, Instant updatedAt) {
    public static PaymentResponse from(PaymentTransaction payment) {
        return new PaymentResponse(payment.getId(), payment.getOrderId(), payment.getCustomerId(),
                payment.getAmount(), payment.getCurrencyCode(), payment.getStatus(),
                payment.getProviderReference(), payment.getFailureReason(),
                payment.getCreatedAt(), payment.getUpdatedAt());
    }
}
