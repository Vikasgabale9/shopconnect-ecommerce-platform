package com.commerceflow.order.reliability;
import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
public interface InboxRepository extends JpaRepository<ProcessedEvent,UUID> {}
