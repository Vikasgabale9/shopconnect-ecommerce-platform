package com.commerceflow.events;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CommerceEventTest {
    @Test
    void createsEnvelopeWithImmutablePayloadCopy() {
        var payload = new java.util.HashMap<String, Object>();
        payload.put("orderId", UUID.randomUUID().toString());
        CommerceEvent event = new CommerceEvent(UUID.randomUUID(), EventTypes.ORDER_CREATED, 1,
                UUID.randomUUID(), UUID.randomUUID(), null, Instant.now(), "order-service", payload);
        payload.put("unexpected", true);

        assertFalse(event.payload().containsKey("unexpected"));
        assertThrows(UnsupportedOperationException.class, () -> event.payload().put("x", "y"));
    }

    @Test
    void rejectsMissingEventIdentity() {
        assertThrows(IllegalArgumentException.class, () -> new CommerceEvent(
                null, EventTypes.ORDER_CREATED, 1, UUID.randomUUID(), null, null,
                Instant.now(), "order-service", Map.of()));
    }

    @Test
    void rejectsUnsupportedEventVersion() {
        assertThrows(IllegalArgumentException.class, () -> new CommerceEvent(
                UUID.randomUUID(), EventTypes.ORDER_CREATED, 0, UUID.randomUUID(), null, null,
                Instant.now(), "order-service", Map.of()));
    }
}
