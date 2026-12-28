package com.commerceflow.inventory.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.inventory.exception.InventoryNotFoundException;
import com.commerceflow.inventory.service.InventoryService;
import com.commerceflow.inventory.reliability.InboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class InventorySagaCommandListener {
    private static final Logger log = LoggerFactory.getLogger(InventorySagaCommandListener.class);
    private final InventoryService inventory;
    private final InventoryEventPublisher publisher;
    private final InboxService inbox;

    public InventorySagaCommandListener(InventoryService inventory, InventoryEventPublisher publisher, InboxService inbox) {
        this.inventory = inventory;
        this.publisher = publisher; this.inbox = inbox;
    }

    @KafkaListener(topics = "commerce.inventory.commit.requested", containerFactory = "commerceEventListenerFactory")
    public void commit(CommerceEvent event, Acknowledgment acknowledgment) {
        if (inbox.alreadyProcessed(event.eventId())) { acknowledgment.acknowledge(); return; }
        boolean committed = true;
        String failureReason = null;
        try {
            inventory.commitOrderReservations(event.aggregateId());
        } catch (IllegalArgumentException | IllegalStateException | InventoryNotFoundException ex) {
            committed = false;
            failureReason = ex.getMessage();
            // Payment already succeeded. If commit was rejected because a hold expired or
            // inventory state is inconsistent, release any remaining active holds so stock
            // is not stranded. A refund is not automatic in this simulated-payment project.
            try {
                inventory.releaseOrderReservations(event.aggregateId());
            } catch (IllegalArgumentException | IllegalStateException | InventoryNotFoundException compensationEx) {
                failureReason = failureReason + "; remaining-hold compensation failed: " + compensationEx.getMessage();
                log.error("Could not release remaining reservations after commit failure for order {}", event.aggregateId(), compensationEx);
            }
        }
        // Publish outside the business-operation catch: broker failures must trigger redelivery,
        // not be misreported as a failed inventory commit.
        publisher.publishCommitOutcome(event.aggregateId(), committed, failureReason);
        inbox.markProcessed(event.eventId());
        acknowledgment.acknowledge();
        log.info("Inventory commit command processed for order {} (committed={})", event.aggregateId(), committed);
    }

    @KafkaListener(topics = "commerce.inventory.release.requested", containerFactory = "commerceEventListenerFactory")
    public void release(CommerceEvent event, Acknowledgment acknowledgment) {
        if (inbox.alreadyProcessed(event.eventId())) { acknowledgment.acknowledge(); return; }
        boolean released = true;
        String failureReason = null;
        try {
            inventory.releaseOrderReservations(event.aggregateId());
        } catch (IllegalArgumentException | IllegalStateException | InventoryNotFoundException ex) {
            released = false;
            failureReason = ex.getMessage();
        }
        publisher.publishReleaseOutcome(event.aggregateId(), released, failureReason);
        inbox.markProcessed(event.eventId());
        acknowledgment.acknowledge();
        log.info("Inventory release command processed for order {} (released={})", event.aggregateId(), released);
    }
}
