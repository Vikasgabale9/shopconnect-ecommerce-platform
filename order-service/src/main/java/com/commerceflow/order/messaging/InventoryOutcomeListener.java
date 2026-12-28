package com.commerceflow.order.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.order.service.OrderWorkflowService;
import com.commerceflow.order.reliability.InboxService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InventoryOutcomeListener {
    private final OrderWorkflowService workflowService; private final InboxService inbox;
    public InventoryOutcomeListener(OrderWorkflowService workflowService, InboxService inbox) { this.workflowService = workflowService; this.inbox = inbox; }
    private boolean duplicate(CommerceEvent event, Acknowledgment ack) { if (inbox.alreadyProcessed(event.eventId())) { ack.acknowledge(); return true; } return false; }
    private void done(CommerceEvent event, Acknowledgment ack) { inbox.markProcessed(event.eventId()); ack.acknowledge(); }

    @KafkaListener(topics = "commerce.inventory.reserved", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryReserved(CommerceEvent event, Acknowledgment ack) { if (duplicate(event, ack)) return; workflowService.inventoryReserved(event.aggregateId()); done(event, ack); }

    @KafkaListener(topics = "commerce.inventory.rejected", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryRejected(CommerceEvent event, Acknowledgment ack) { if (duplicate(event, ack)) return; workflowService.inventoryRejected(event.aggregateId()); done(event, ack); }

    @KafkaListener(topics = "commerce.inventory.committed", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryCommitted(CommerceEvent event, Acknowledgment ack) { if (duplicate(event, ack)) return; workflowService.inventoryCommitted(event.aggregateId()); done(event, ack); }

    @KafkaListener(topics = "commerce.inventory.released", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryReleased(CommerceEvent event, Acknowledgment ack) { if (duplicate(event, ack)) return; workflowService.inventoryReleased(event.aggregateId()); done(event, ack); }

    @KafkaListener(topics = "commerce.inventory.commit.failed", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryCommitFailed(CommerceEvent event, Acknowledgment ack) { if (duplicate(event, ack)) return; workflowService.inventoryCommitFailed(event.aggregateId()); done(event, ack); }

    @KafkaListener(topics = "commerce.inventory.release.failed", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onInventoryReleaseFailed(CommerceEvent event, Acknowledgment ack) { if (duplicate(event, ack)) return; workflowService.inventoryReleaseFailed(event.aggregateId()); done(event, ack); }
}
