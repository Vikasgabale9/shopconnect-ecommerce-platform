# Phase 9 — Payment Service

## Scope
The Payment Service consumes `InventoryReserved`, creates one simulated payment transaction per order in `payment_db`, and publishes either `PaymentSucceeded` or `PaymentFailed`. It does not call a real payment provider and does not coordinate inventory compensation or order-state transitions; those belong to Phase 10.

## Event data flow
1. Order Service publishes `OrderCreated` with item lines, authoritative total amount, currency and customer ID.
2. Inventory Service reserves stock atomically. It copies the customer ID, total amount and currency into `InventoryReserved` only after successful reservation.
3. Payment Service consumes `commerce.inventory.reserved`, validates the required fields and persists the simulated result.
4. Payment Service publishes `commerce.payment.succeeded` or `commerce.payment.failed`.
5. The Kafka message is acknowledged only after the payment result is persisted and the outcome event send completes.

## Simulation switch
- `PAYMENT_SIMULATION_OUTCOME=SUCCESS` (default)
- `PAYMENT_SIMULATION_OUTCOME=FAILURE`

Set the variable in the Payment Service process environment before starting it. The failure result uses `SIMULATED_PAYMENT_DECLINED`. This switch is for local demonstration only. The root `.env` file is used by Docker Compose and is not automatically loaded by a manually launched Spring Boot process.

PowerShell (from the project root):
```powershell
$env:PAYMENT_SIMULATION_OUTCOME = "FAILURE"
mvn -pl payment-service -am spring-boot:run
```

For the normal success path, set it to `SUCCESS` or remove the variable. Bash:
```bash
PAYMENT_SIMULATION_OUTCOME=FAILURE mvn -pl payment-service -am spring-boot:run
```

## Persistence and idempotency
- Payment Service owns `payment_db` and its Flyway migration.
- `order_id` is unique, enforcing at most one payment transaction per order in this phase.
- Replayed `InventoryReserved` events return the existing transaction if customer, amount and currency match. A mismatched replay is rejected.
- The existing transaction's outcome is re-published on a replay, allowing a downstream consumer to recover from a lost event. A durable inbox/outbox and retry/DLT policy are deferred to Phase 11.

## Unit tests
`PaymentServiceTest` covers successful and failed simulation outcomes, matching duplicate-event replay, mismatched replay rejection, and invalid amount rejection. These tests are included but have not been executed in this environment.

## API
- `GET /api/payments/orders/{orderId}` — retrieve the payment for an order.
- `GET /api/payments/{paymentId}` — retrieve a payment by ID.

Both are also routed through the API Gateway at `/api/payments/**`.

## Important limitations
- This is a deterministic payment simulator, not payment processing or a security boundary.
- No card, bank, wallet or payment-instrument data is accepted or stored.
- No real provider reference exists; `provider_reference` is a generated `SIM-...` identifier.
- There is no transactional outbox/inbox, durable retry policy, dead-letter topic or saga compensation yet.
- Payment Service does not update Order Service status in this phase; Phase 10 owns saga orchestration.
- At-least-once Kafka delivery remains the model. Database uniqueness makes this service's order-level payment creation idempotent, but does not create global exactly-once delivery.

> **Reliability update:** The direct-publication/no-outbox limitation described in this historical phase document was addressed in Phase 11 by the service-local outbox and inbox implementation. See `phase-11-reliability-recovery.md` for the current delivery design and remaining caveats.
