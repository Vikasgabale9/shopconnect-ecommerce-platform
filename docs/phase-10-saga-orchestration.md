# Phase 10 — Saga Orchestration and Compensation

## Goal
Coordinate the distributed order → inventory → payment → inventory-finalization workflow without a distributed database transaction. Each service commits only to its own database; Kafka carries commands and outcomes.

## Happy path
1. Order Service persists the order and publishes `OrderCreated`.
2. Inventory Service reserves all order lines atomically and publishes `InventoryReserved`.
3. Payment Service records its simulated result and publishes `PaymentSucceeded`.
4. Order Service validates that the order is awaiting payment completion and publishes `InventoryCommitRequested`.
5. Inventory Service commits all reservations in one local transaction and publishes `InventoryCommitted`.
6. Order Service transitions the order to `CONFIRMED`.

## Compensation path
1. Payment Service publishes `PaymentFailed`.
2. Order Service publishes `InventoryReleaseRequested`.
3. Inventory Service releases all active reservations in one local transaction and publishes `InventoryReleased`.
4. Order Service transitions the order to `PAYMENT_FAILED`.

## Failure states
- `FULFILLMENT_FAILED`: payment succeeded but inventory could not be committed (for example, a reservation expired before commit). This requires an operator/refund workflow; automatic refund is not implemented because the provider is simulated.
- `COMPENSATION_REQUIRED`: payment failed but inventory release could not safely complete. This is an explicit operational exception, not a silently successful compensation.
- Business command failures emit `InventoryCommitFailed` or `InventoryReleaseFailed`. Unexpected infrastructure failures are not converted into business failures; the Kafka listener leaves the record unacknowledged for redelivery.

## Idempotency and transaction boundaries
- Inventory commit/release commands are order-scoped and idempotent when all reservations are already in the target terminal state.
- Inventory operations lock order reservations and then stock rows in stable product UUID order.
- All reservation mutations for an order occur in one inventory database transaction.
- Order state transitions are idempotent for repeated terminal outcomes.
- Payment outcome and inventory outcome listeners use independent consumer groups; the payment outcome can arrive before the Order Service processes its earlier `InventoryReserved` record. Final transitions therefore accept `PENDING` as well as `INVENTORY_RESERVED` when a later commit/release result proves the preceding steps occurred.
- Kafka is at-least-once. This phase does not claim exactly-once delivery. Durable inbox/outbox, retry backoff and DLT are Phase 11.

## Database migration
The Phase 9 `V1__create_order_tables.sql` migration remains unchanged. Phase 10 adds `V2__allow_saga_terminal_order_statuses.sql` to expand the order status constraint without changing an already-applied Flyway migration checksum.

## New topics
- `commerce.inventory.commit.requested`
- `commerce.inventory.release.requested`
- `commerce.inventory.commit.failed`
- `commerce.inventory.release.failed`

Existing outcome topics `commerce.inventory.committed` and `commerce.inventory.released` are now actively consumed by Order Service.

## Known limitations
- A process can commit a local DB transaction and fail before publishing its Kafka outcome. Without an outbox (Phase 11), this can leave the saga waiting until source redelivery/recovery.
- Duplicate event handling is state-aware but not backed by a durable inbox table yet.
- No automated refund is performed for a payment-success/inventory-commit-failure case.
- Order cancellation remains restricted to `PENDING`; cancellation after inventory reservation needs a separate cancel saga.
- No live Kafka/PostgreSQL runtime test was performed as part of this archive build.

## Runtime acceptance checklist
1. Start PostgreSQL and Kafka, then run `infrastructure/kafka/create-topics.sh` so the four new command/failure topics exist.
2. Start Eureka, Gateway, Product, Inventory, Order and Payment services.
3. Create an active product and initialize stock; create an order with sufficient inventory.
4. Run Payment Service with `PAYMENT_SIMULATION_OUTCOME=SUCCESS`; verify payment is stored, inventory reserved quantity returns to zero while on-hand decreases, and order becomes `CONFIRMED` only after `InventoryCommitted`.
5. Run Payment Service with `PAYMENT_SIMULATION_OUTCOME=FAILURE`; create a new order; verify inventory reserved quantity returns to zero, on-hand remains unchanged, and order becomes `PAYMENT_FAILED` only after `InventoryReleased`.
6. Allow a reservation to expire before payment completion; on simulated success verify the order becomes `FULFILLMENT_FAILED`, active remaining holds are released where possible, and the failure is visible for manual refund/operations handling.
7. Replay a commit/release command and verify inventory state is not mutated twice.
8. Verify broker publication failures are not acknowledged as business outcomes; inspect listener logs and redelivery behavior.
9. Query `GET /api/orders/{id}` and verify the terminal saga status.

## Included automated tests
- `CustomerOrderSagaTransitionTest`: happy path, payment-failure path, out-of-order terminal outcome, explicit compensation-required state, and rejection of an invalid transition.
- `InventorySagaOperationsTest`: atomic order commit, idempotent commit replay, atomic release, idempotent release replay, and expired-reservation commit rejection.
- Tests are included but not executed in the current environment.

> **Reliability update:** The direct-publication/no-outbox limitation described in this historical phase document was addressed in Phase 11 by the service-local outbox and inbox implementation. See `phase-11-reliability-recovery.md` for the current delivery design and remaining caveats.
