package com.commerceflow.order.messaging;

import com.commerceflow.events.CommerceEvent;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import com.commerceflow.order.reliability.OutboxService;
import org.springframework.stereotype.Component;

@Component
public class SagaCommandPublisher {
    private final OutboxService outbox;

    public SagaCommandPublisher(OutboxService outbox) { this.outbox = outbox; }

    public void requestCommit(UUID orderId, UUID causationId) {
        publish("commerce.inventory.commit.requested", "InventoryCommitRequested", orderId, causationId);
    }

    public void requestRelease(UUID orderId, UUID causationId) {
        publish("commerce.inventory.release.requested", "InventoryReleaseRequested", orderId, causationId);
    }

    private void publish(String topic, String type, UUID orderId, UUID causationId) {
        CommerceEvent event = new CommerceEvent(UUID.randomUUID(), type, 1, orderId, orderId, causationId,
                Instant.now(), "order-service", Map.of("orderId", orderId.toString()));
        outbox.enqueue(topic, orderId.toString(), event);
    }
}
