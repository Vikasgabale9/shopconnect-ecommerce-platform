package com.commerceflow.payment.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.payment.dto.PaymentResponse;
import com.commerceflow.payment.service.PaymentService;
import com.commerceflow.payment.reliability.InboxService;
import java.math.BigDecimal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InventoryReservedListener {
    private static final Logger log = LoggerFactory.getLogger(InventoryReservedListener.class);
    private final PaymentService paymentService;
    private final PaymentEventPublisher publisher;
    private final InboxService inbox;

    public InventoryReservedListener(PaymentService paymentService, PaymentEventPublisher publisher, InboxService inbox) {
        this.paymentService = paymentService;
        this.publisher = publisher; this.inbox = inbox;
    }

    @KafkaListener(topics = "commerce.inventory.reserved", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryReserved(CommerceEvent event, Acknowledgment acknowledgment) {
        if (!"InventoryReserved".equals(event.eventType())) {
            throw new IllegalArgumentException("Unsupported event type: " + event.eventType());
        }
        if (inbox.alreadyProcessed(event.eventId())) { acknowledgment.acknowledge(); return; }
        var payload = event.payload();
        UUID orderId = event.aggregateId();
        UUID customerId = UUID.fromString(required(payload, "customerId"));
        BigDecimal amount = new BigDecimal(required(payload, "totalAmount"));
        String currencyCode = required(payload, "currencyCode");
        PaymentResponse payment = paymentService.processReservedOrder(orderId, customerId, amount, currencyCode);
        publisher.publishOutcome(payment);
        inbox.markProcessed(event.eventId());
        acknowledgment.acknowledge();
        log.info("Payment {} for order {} processed with status {}", payment.id(), orderId, payment.status());
    }

    private String required(java.util.Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value == null || value.toString().isBlank()) throw new IllegalArgumentException("InventoryReserved event missing " + key);
        return value.toString();
    }
}
