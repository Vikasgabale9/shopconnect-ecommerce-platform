package com.commerceflow.events;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Transport-only event envelope shared by services.
 * Payload values must be JSON-compatible primitives, maps, lists, or DTO-shaped maps.
 */
public record CommerceEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        UUID aggregateId,
        UUID correlationId,
        UUID causationId,
        Instant occurredAt,
        String producer,
        Map<String, Object> payload
) {
    public CommerceEvent {
        if (eventId == null) throw new IllegalArgumentException("eventId is required");
        if (eventType == null || eventType.isBlank()) throw new IllegalArgumentException("eventType is required");
        if (eventVersion < 1) throw new IllegalArgumentException("eventVersion must be at least 1");
        if (aggregateId == null) throw new IllegalArgumentException("aggregateId is required");
        if (occurredAt == null) throw new IllegalArgumentException("occurredAt is required");
        if (producer == null || producer.isBlank()) throw new IllegalArgumentException("producer is required");
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
