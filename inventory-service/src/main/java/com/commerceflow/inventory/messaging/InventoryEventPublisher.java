package com.commerceflow.inventory.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.events.EventTypes;
import com.commerceflow.inventory.dto.ReservationResponse;
import java.time.Instant;
import java.util.*;
import com.commerceflow.inventory.reliability.OutboxService;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventPublisher {
    private final OutboxService outbox;
    public InventoryEventPublisher(OutboxService outbox) { this.outbox = outbox; }

    public void publishReserved(UUID orderId, UUID customerId, List<ReservationResponse> reservations, java.math.BigDecimal totalAmount, String currencyCode) {
        List<Map<String, Object>> items = reservations.stream().map(r -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("reservationId", r.id().toString()); item.put("productId", r.productId().toString()); item.put("quantity", r.quantity()); return item;
        }).toList();
        publish("commerce.inventory.reserved", new CommerceEvent(UUID.randomUUID(), EventTypes.INVENTORY_RESERVED, 1, orderId, orderId, null,
                Instant.now(), "inventory-service", Map.of("orderId", orderId.toString(), "customerId", customerId.toString(),
                "reservations", items, "totalAmount", totalAmount.toPlainString(), "currencyCode", currencyCode)));
    }

    public void publishRejected(UUID orderId, String reason) {
        publish("commerce.inventory.rejected", new CommerceEvent(UUID.randomUUID(), EventTypes.INVENTORY_REJECTED, 1, orderId, orderId, null,
                Instant.now(), "inventory-service", Map.of("orderId", orderId.toString(), "reason", safeReason(reason))));
    }

    public void publishCommitOutcome(UUID orderId, boolean committed, String reason) {
        String topic = committed ? "commerce.inventory.committed" : "commerce.inventory.commit.failed";
        String type = committed ? "InventoryCommitted" : "InventoryCommitFailed";
        Map<String,Object> payload = new LinkedHashMap<>(); payload.put("orderId", orderId.toString());
        if (reason != null) payload.put("reason", safeReason(reason));
        publish(topic, new CommerceEvent(UUID.randomUUID(), type, 1, orderId, orderId, null, Instant.now(), "inventory-service", payload));
    }

    public void publishReleaseOutcome(UUID orderId, boolean released, String reason) {
        String topic = released ? "commerce.inventory.released" : "commerce.inventory.release.failed";
        String type = released ? "InventoryReleased" : "InventoryReleaseFailed";
        Map<String,Object> payload = new LinkedHashMap<>(); payload.put("orderId", orderId.toString());
        if (reason != null) payload.put("reason", safeReason(reason));
        publish(topic, new CommerceEvent(UUID.randomUUID(), type, 1, orderId, orderId, null, Instant.now(), "inventory-service", payload));
    }

    private void publish(String topic, CommerceEvent event) {
        outbox.enqueue(topic, event.aggregateId().toString(), event);
    }
    private String safeReason(String reason) {
        if (reason == null || reason.isBlank()) return "Inventory operation failed";
        return reason.length() > 300 ? reason.substring(0, 300) : reason;
    }
}
