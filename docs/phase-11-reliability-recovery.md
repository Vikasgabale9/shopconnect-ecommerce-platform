# Phase 11 — Reliability and Failure Recovery

## Scope

This phase adds durable event publication and consumer replay protection to Order, Inventory and Payment services.

## Transactional outbox

Each service now owns an `event_outbox` table in its own database. Application publishers persist serialized `CommerceEvent` envelopes to the local outbox rather than sending directly to Kafka. A scheduled relay publishes due rows and marks successful rows as `PUBLISHED`.

- Producer delivery uses `acks=all` and Kafka producer idempotence.
- Relay workers claim rows with PostgreSQL `FOR UPDATE SKIP LOCKED`, avoiding two service instances claiming the same due row simultaneously.
- Failed sends use exponential retry delays (1, 2, 4, 8... seconds, capped at 256 seconds) and a configurable maximum attempt count.
- Rows exceeding the attempt limit move to `DEAD`; they are retained for operator inspection and manual replay.
- Order creation writes `OrderCreated` to the Order Service outbox in the same transaction as the order row.
- Payment and Order saga listeners write their outgoing events/commands and inbox record in the same local transaction as their local state updates.
- Inventory business operations are idempotent and are followed by durable outbox writes. The Inventory listeners deliberately do not wrap business rejection handling in an outer transaction, because caught exceptions from nested transactional operations can mark the transaction rollback-only.

## Transactional inbox

Each service now owns an `event_inbox` table keyed by the incoming event UUID. Consumers check the inbox before handling an event, record successful processing, and acknowledge duplicates without re-running business work.

Inventory reservation and payment processing also retain their own business-level idempotency constraints. This is important because inbox recording and a business operation are not atomic in every Inventory rejection/replay path.

## Retry and dead-letter handling

All three Kafka listener factories use a bounded retry handler: one initial attempt plus three retries, with a one-second fixed interval. After retries are exhausted, the failed message is published to the matching `<source-topic>.DLT` topic. The DLT topics are included in `topics.txt` and `create-topics.sh`.

## Operational recovery

Inspect dead outbox rows:

```sql
SELECT event_id, topic, status, attempts, next_attempt_at, last_error, created_at
FROM event_outbox
WHERE status = 'DEAD'
ORDER BY created_at;
```

Requeue a verified outbox event after resolving the cause:

```sql
UPDATE event_outbox
SET status = 'PENDING', attempts = 0, next_attempt_at = NOW(), last_error = NULL
WHERE event_id = '<event-uuid>' AND status = 'DEAD';
```

Inspect consumer inbox history:

```sql
SELECT event_id, processed_at FROM event_inbox ORDER BY processed_at DESC;
```

For a DLT message, inspect the original topic, key, payload and exception headers before replaying it. Do not blindly replay payment or inventory commands in production.

## Delivery semantics and limitations

- The system provides at-least-once event delivery with idempotent processing; it does not claim end-to-end exactly-once processing.
- A process can publish to Kafka successfully and crash before marking the outbox row published. The event can be delivered again; consumers must remain idempotent.
- Outbox polling is designed for PostgreSQL and uses `SKIP LOCKED`. Production deployments should monitor oldest pending row age, dead rows, DLT volume and relay lag.
- The current relay sends while holding a database transaction and waits for broker acknowledgement. This is simple and safe for this demonstration but should be optimized for throughput in a larger deployment.
- Inbox rows are retained indefinitely in this phase. Production retention/partitioning and archive policy are future operational work.
- DLT replay tooling/UI and automated compensation from DLT are not included.
- Kafka and PostgreSQL failure-injection tests have not been run in this environment.

## Runtime acceptance checklist

1. Start PostgreSQL and Kafka and run `infrastructure/kafka/create-topics.sh`.
2. Start all services and verify each database applies its new outbox/inbox migration.
3. Create an order while Kafka is unavailable; verify the order and `OrderCreated` outbox row commit together.
4. Restore Kafka; verify the relay publishes the pending event and marks it `PUBLISHED`.
5. Stop Kafka after event enqueue; verify retry count and next-attempt time increase, then delivery resumes when Kafka returns.
6. Force repeated publication failure; verify the row becomes `DEAD` after the configured attempt limit.
7. Replay a previously processed event; verify the inbox suppresses duplicate work.
8. Force a consumer exception; verify bounded retries and eventual publication to `<topic>.DLT`.
9. Verify duplicate payment and inventory requests do not create duplicate business effects.
10. Inspect all `DEAD` outbox rows and DLT topics; verify recovery is operator-controlled.
