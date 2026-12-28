package com.commerceflow.inventory.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.inventory.dto.OrderInventoryLine;
import com.commerceflow.inventory.dto.ReservationResponse;
import com.commerceflow.inventory.exception.InventoryNotFoundException;
import com.commerceflow.inventory.service.InventoryService;
import com.commerceflow.inventory.reliability.InboxService;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class OrderCreatedListener {
    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);
    private final InventoryService inventoryService;
    private final InventoryEventPublisher publisher;
    private final InboxService inbox;

    public OrderCreatedListener(InventoryService inventoryService, InventoryEventPublisher publisher, InboxService inbox) {
        this.inventoryService = inventoryService;
        this.publisher = publisher; this.inbox = inbox;
    }

    @KafkaListener(topics = "commerce.order.created", containerFactory = "commerceEventListenerFactory")
    public void onOrderCreated(CommerceEvent event, Acknowledgment acknowledgment) {
        UUID orderId = event.aggregateId();
        if (inbox.alreadyProcessed(event.eventId())) { acknowledgment.acknowledge(); return; }
        if (!"OrderCreated".equals(event.eventType())) {
            throw new IllegalArgumentException("Unsupported event type: " + event.eventType());
        }

        List<OrderInventoryLine> lines;
        UUID customerId;
        java.math.BigDecimal totalAmount;
        String currencyCode;
        try {
            lines = readLines(event.payload().get("items"));
            Object amountValue = event.payload().get("totalAmount");
            Object currencyValue = event.payload().get("currencyCode");
            Object customerValue = event.payload().get("customerId");
            if (amountValue == null || currencyValue == null || customerValue == null) {
                throw new IllegalArgumentException("OrderCreated event requires customerId, totalAmount and currencyCode");
            }
            totalAmount = new java.math.BigDecimal(amountValue.toString());
            currencyCode = currencyValue.toString();
            customerId = UUID.fromString(customerValue.toString());
            if (totalAmount.signum() <= 0 || totalAmount.scale() > 2 || totalAmount.precision() > 14
                    || !currencyCode.matches("[A-Z]{3}")) {
                throw new IllegalArgumentException("Order payment amount or currency is invalid");
            }
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid OrderCreated event for order {}: {}", orderId, ex.getMessage());
            publisher.publishRejected(orderId, ex.getMessage());
            inbox.markProcessed(event.eventId());
            acknowledgment.acknowledge();
            return;
        }

        List<ReservationResponse> reservations;
        try {
            reservations = inventoryService.reserveOrderInventory(orderId, lines);
        } catch (IllegalArgumentException | IllegalStateException | InventoryNotFoundException ex) {
            log.warn("Inventory reservation rejected for order {}: {}", orderId, ex.getMessage());
            publisher.publishRejected(orderId, ex.getMessage());
            inbox.markProcessed(event.eventId());
            acknowledgment.acknowledge();
            return;
        }

        // Do not classify an event-publication failure as a business stock rejection.
        // Leave the source message unacknowledged so Kafka can redeliver it.
        publisher.publishReserved(orderId, customerId, reservations, totalAmount, currencyCode);
        inbox.markProcessed(event.eventId());
        acknowledgment.acknowledge();
    }

    private List<OrderInventoryLine> readLines(Object raw) {
        if (!(raw instanceof List<?> items) || items.isEmpty()) {
            throw new IllegalArgumentException("OrderCreated event has no items");
        }
        List<OrderInventoryLine> result = new ArrayList<>();
        for (Object value : items) {
            if (!(value instanceof Map<?, ?> item)) {
                throw new IllegalArgumentException("Invalid order item in event payload");
            }
            Object productId = item.get("productId");
            Object quantity = item.get("quantity");
            if (productId == null || quantity == null) {
                throw new IllegalArgumentException("Order item requires productId and quantity");
            }
            result.add(new OrderInventoryLine(UUID.fromString(productId.toString()),
                    Integer.parseInt(quantity.toString())));
        }
        return result;
    }
}
