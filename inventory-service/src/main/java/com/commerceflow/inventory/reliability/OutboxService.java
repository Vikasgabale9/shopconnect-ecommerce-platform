package com.commerceflow.inventory.reliability;

import com.commerceflow.events.CommerceEvent; import com.fasterxml.jackson.databind.ObjectMapper; import java.time.Instant; import org.slf4j.Logger; import org.slf4j.LoggerFactory; import org.springframework.beans.factory.annotation.Value; import org.springframework.kafka.core.KafkaTemplate; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;

@Service public class OutboxService {
 private static final Logger log=LoggerFactory.getLogger(OutboxService.class); private final OutboxRepository repository; private final ObjectMapper mapper; private final KafkaTemplate<String,CommerceEvent> kafka; private final int maxAttempts;
 public OutboxService(OutboxRepository repository,ObjectMapper mapper,KafkaTemplate<String,CommerceEvent> kafka,@Value("${commerceflow.reliability.outbox-max-attempts:12}") int maxAttempts){this.repository=repository;this.mapper=mapper;this.kafka=kafka;this.maxAttempts=maxAttempts;}
 @Transactional public void enqueue(String topic,String key,CommerceEvent event){try{if(repository.findByEventId(event.eventId()).isEmpty()) repository.save(new OutboxMessage(event.eventId(),topic,key,mapper.writeValueAsString(event)));}catch(Exception ex){throw new IllegalStateException("Could not persist event to outbox",ex);}}
 @Transactional @Scheduled(fixedDelayString="${commerceflow.reliability.outbox-poll-ms:1000}") public void relay(){var due=repository.lockDueBatch(Instant.now(),50); for(OutboxMessage row:due){try{CommerceEvent event=mapper.readValue(row.getEventJson(),CommerceEvent.class);kafka.send(row.getTopic(),row.getMessageKey(),event).get();markPublished(row.getId());}catch(Exception ex){markFailed(row.getId(),ex);log.warn("Outbox event {} delivery attempt failed",row.getEventId(),ex);}}}
 @Transactional public void markPublished(java.util.UUID id){repository.findById(id).ifPresent(OutboxMessage::published);}
 @Transactional public void markFailed(java.util.UUID id,Throwable ex){repository.findById(id).ifPresent(row->row.failed(ex,maxAttempts));}
}
