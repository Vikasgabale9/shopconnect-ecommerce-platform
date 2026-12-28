package com.commerceflow.inventory.reliability;
import java.time.Instant; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param;
public interface OutboxRepository extends JpaRepository<OutboxMessage,UUID> {
 Optional<OutboxMessage> findByEventId(UUID eventId);
 @Query(value="SELECT * FROM event_outbox WHERE status='PENDING' AND next_attempt_at <= :now ORDER BY created_at LIMIT :batchSize FOR UPDATE SKIP LOCKED", nativeQuery=true)
 List<OutboxMessage> lockDueBatch(@Param("now") Instant now,@Param("batchSize") int batchSize);
}
