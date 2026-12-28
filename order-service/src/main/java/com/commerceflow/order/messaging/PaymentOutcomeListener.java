package com.commerceflow.order.messaging;

import com.commerceflow.events.CommerceEvent;
import com.commerceflow.order.service.OrderWorkflowService;
import com.commerceflow.order.reliability.InboxService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PaymentOutcomeListener {
    private final OrderWorkflowService workflow;
    private final SagaCommandPublisher commands;
    private final InboxService inbox;

    public PaymentOutcomeListener(OrderWorkflowService workflow, SagaCommandPublisher commands, InboxService inbox) {
        this.workflow = workflow; this.commands = commands; this.inbox = inbox;
    }

    @KafkaListener(topics = "commerce.payment.succeeded", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onPaymentSucceeded(CommerceEvent event, Acknowledgment ack) {
        if (inbox.alreadyProcessed(event.eventId())) { ack.acknowledge(); return; }
        workflow.requestInventoryCommit(event.aggregateId());
        commands.requestCommit(event.aggregateId(), event.eventId());
        inbox.markProcessed(event.eventId());
        ack.acknowledge();
    }

    @KafkaListener(topics = "commerce.payment.failed", containerFactory = "commerceEventListenerFactory")
    @Transactional
    public void onPaymentFailed(CommerceEvent event, Acknowledgment ack) {
        if (inbox.alreadyProcessed(event.eventId())) { ack.acknowledge(); return; }
        workflow.requestInventoryRelease(event.aggregateId());
        commands.requestRelease(event.aggregateId(), event.eventId());
        inbox.markProcessed(event.eventId());
        ack.acknowledge();
    }
}
