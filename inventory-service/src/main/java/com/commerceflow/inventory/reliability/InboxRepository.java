package com.commerceflow.inventory.reliability;
import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
public interface InboxRepository extends JpaRepository<ProcessedEvent,UUID> {}
