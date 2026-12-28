package com.commerceflow.inventory.reliability;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="event_inbox") public class ProcessedEvent { @Id @Column(name="event_id") private UUID eventId; @Column(name="processed_at",nullable=false) private Instant processedAt=Instant.now(); protected ProcessedEvent(){} public ProcessedEvent(UUID id){this.eventId=id;} }
