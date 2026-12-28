package com.commerceflow.inventory.reliability;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="event_outbox", indexes={@Index(name="idx_outbox_due", columnList="status,next_attempt_at")})
public class OutboxMessage {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="event_id",nullable=false,unique=true) private UUID eventId;
 @Column(nullable=false,length=180) private String topic;
 @Column(name="message_key",nullable=false,length=180) private String messageKey;
 @Column(name="event_json",nullable=false,columnDefinition="text") private String eventJson;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private OutboxStatus status=OutboxStatus.PENDING;
 @Column(nullable=false) private int attempts=0;
 @Column(name="next_attempt_at",nullable=false) private Instant nextAttemptAt=Instant.now();
 @Column(name="last_error",length=1000) private String lastError;
 @Column(name="created_at",nullable=false) private Instant createdAt=Instant.now();
 @Column(name="published_at") private Instant publishedAt;
 protected OutboxMessage() {}
 public OutboxMessage(UUID eventId,String topic,String key,String json) {this.eventId=eventId;this.topic=topic;this.messageKey=key;this.eventJson=json;}
 public UUID getId(){return id;} public UUID getEventId(){return eventId;} public String getTopic(){return topic;} public String getMessageKey(){return messageKey;} public String getEventJson(){return eventJson;} public OutboxStatus getStatus(){return status;} public int getAttempts(){return attempts;} public Instant getNextAttemptAt(){return nextAttemptAt;}
 public void published(){status=OutboxStatus.PUBLISHED;publishedAt=Instant.now();lastError=null;}
 public void failed(Throwable ex,int maxAttempts){attempts++;lastError=(ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage()).substring(0,Math.min(900,(ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage()).length())); if(attempts>=maxAttempts){status=OutboxStatus.DEAD;} else {long delay=Math.min(300,1L << Math.min(Math.max(attempts-1,0),8));nextAttemptAt=Instant.now().plusSeconds(delay);}}
}
