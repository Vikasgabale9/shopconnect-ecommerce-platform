package com.commerceflow.order.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.events.EventTypes;
import com.commerceflow.order.dto.OrderResponse;
import java.time.Instant;
import java.util.*;
import com.commerceflow.order.reliability.OutboxService;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {
    private final OutboxService outbox;

    public OrderEventPublisher(OutboxService outbox) { this.outbox = outbox; }

    public void publishOrderCreated(OrderResponse order) {
        List<Map<String, Object>> items = order.items().stream().map(item -> {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("productId", item.productId().toString());
            value.put("quantity", item.quantity());
            return value;
        }).toList();

        CommerceEvent event = new CommerceEvent(
                UUID.randomUUID(), EventTypes.ORDER_CREATED, 1, order.id(), order.id(), null,
                Instant.now(), "order-service",
                Map.of("orderId", order.id().toString(),
                       "customerId", order.customerId().toString(),
                       "totalAmount", order.totalAmount().toPlainString(),
                       "currencyCode", order.currencyCode(),
                       "items", items));
        outbox.enqueue("commerce.order.created", order.id().toString(), event);
    }
}
