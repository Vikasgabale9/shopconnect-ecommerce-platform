package com.commerceflow.inventory.reliability;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutboxMessageTest {
 @Test void failedDeliverySchedulesRetryWithBackoff() {
  OutboxMessage row=new OutboxMessage(UUID.randomUUID(),"topic","key","{}");
  Instant before=Instant.now(); row.failed(new RuntimeException("broker unavailable"),3);
  assertEquals(OutboxStatus.PENDING,row.getStatus()); assertEquals(1,row.getAttempts());
  assertTrue(row.getNextAttemptAt().isAfter(before));
 }
 @Test void exhaustedDeliveryMovesToDeadState() {
  OutboxMessage row=new OutboxMessage(UUID.randomUUID(),"topic","key","{}");
  row.failed(new RuntimeException("failure"),1);
  assertEquals(OutboxStatus.DEAD,row.getStatus()); assertEquals(1,row.getAttempts());
 }
 @Test void successfulDeliveryMarksPublished() {
  OutboxMessage row=new OutboxMessage(UUID.randomUUID(),"topic","key","{}"); row.published();
  assertEquals(OutboxStatus.PUBLISHED,row.getStatus());
 }
}
