package com.commerceflow.payment.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.events.EventTypes;
import com.commerceflow.payment.dto.PaymentResponse;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import com.commerceflow.payment.reliability.OutboxService;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventPublisher {
    private final OutboxService outbox;

    public PaymentEventPublisher(OutboxService outbox) { this.outbox = outbox; }

    public void publishOutcome(PaymentResponse payment) {
        boolean succeeded = "SUCCEEDED".equals(payment.status().name());
        String eventType = succeeded ? EventTypes.PAYMENT_SUCCEEDED : EventTypes.PAYMENT_FAILED;
        String topic = succeeded ? "commerce.payment.succeeded" : "commerce.payment.failed";
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("paymentId", payment.id().toString());
        payload.put("orderId", payment.orderId().toString());
        payload.put("customerId", payment.customerId().toString());
        payload.put("amount", payment.amount().toPlainString());
        payload.put("currencyCode", payment.currencyCode());
        payload.put("status", payment.status().name());
        payload.put("providerReference", payment.providerReference());
        if (payment.failureReason() != null) payload.put("failureReason", payment.failureReason());

        CommerceEvent event = new CommerceEvent(UUID.randomUUID(), eventType, 1,
                payment.orderId(), payment.orderId(), null, Instant.now(),
                "payment-service", payload);
        outbox.enqueue(topic, payment.orderId().toString(), event);
    }
}
