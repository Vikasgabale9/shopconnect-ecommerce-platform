package com.commerceflow.order.reliability;
import java.util.UUID; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service public class InboxService { private final InboxRepository repository; public InboxService(InboxRepository repository){this.repository=repository;} @Transactional(readOnly=true) public boolean alreadyProcessed(UUID eventId){return repository.existsById(eventId);} @Transactional public void markProcessed(UUID eventId){if(!repository.existsById(eventId)) repository.saveAndFlush(new ProcessedEvent(eventId));} }
