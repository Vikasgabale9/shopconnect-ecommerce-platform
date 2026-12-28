# Phase 8 — Event-Driven Order and Inventory Workflow

## Flow
1. Order Service validates product details and persists a `PENDING` order with immutable item snapshots.
2. Order Service publishes `OrderCreated` to `commerce.order.created`.
3. Inventory Service consumes the event.
4. Inventory Service aggregates duplicate product lines and attempts to reserve all required quantities in one local database transaction.
5. If every product can be reserved, Inventory emits `InventoryReserved` to `commerce.inventory.reserved`.
6. If any product is unavailable, the reservation transaction rolls back and Inventory emits `InventoryRejected` to `commerce.inventory.rejected`.
7. Order Service consumes the outcome and changes the order to `INVENTORY_RESERVED` or `INVENTORY_REJECTED`.

## All-or-nothing reservation
The inventory handler groups order lines by product UUID, locks stock rows in stable UUID order, validates all requested quantities, and creates one reservation per product using an idempotency key derived from order ID and product ID. A failure rolls back the full inventory reservation transaction.

## Duplicate delivery
Reservation idempotency keys prevent duplicate holds when an order-created event is redelivered after successful reservation. The order outcome handler is designed to accept repeat outcomes without regressing an order already in the same target state.

## Deliberate limitations
- No transactional outbox yet. Database commit and Kafka publication are not atomic.
- No durable inbox table yet. Phase 11 strengthens consumer deduplication and recovery.
- No payment processing yet. Phase 9 begins payment workflow.
- This is a demonstration workflow, not a complete production saga.

## Event payloads
`OrderCreated.payload` contains `customerId` and an `items` array. Each item contains `productId` and `quantity`.
`InventoryReserved.payload` contains the reservation IDs and reserved product quantities.
`InventoryRejected.payload` contains a reason.

> **Reliability update:** The direct-publication/no-outbox limitation described in this historical phase document was addressed in Phase 11 by the service-local outbox and inbox implementation. See `phase-11-reliability-recovery.md` for the current delivery design and remaining caveats.
