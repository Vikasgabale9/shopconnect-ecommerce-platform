# Phase 5 — Inventory Service

## Responsibility
Inventory Service is the sole owner of stock quantities and stock reservations. Product Service remains the owner of catalogue data and does not store stock.

## Stock model
Each stock record is keyed by a product UUID and stores `onHand`, `reserved`, and timestamps. Available quantity is calculated as `onHand - reserved`. Negative quantities are rejected.

## Reservation lifecycle
- `RESERVED`: quantity is held temporarily.
- `COMMITTED`: reservation is finalized; on-hand and reserved quantities are both reduced.
- `RELEASED`: held quantity is returned to availability.
- `EXPIRED`: a timed-out hold is released.

Only a reservation in `RESERVED` state can be committed or released. Repeating the same terminal action is safe and returns the current reservation. Conflicting terminal actions are rejected.

## Concurrency and duplicate requests
Stock rows are loaded under a database pessimistic write lock before checking or changing quantities. A caller supplies an idempotency key when reserving stock. The key is unique in the database so retries do not create a second reservation.

## API surface
- `POST /api/inventory/stock` — create initial stock for a product.
- `GET /api/inventory/stock/{productId}` — inspect stock and available quantity.
- `POST /api/inventory/stock/{productId}/adjust` — add or remove on-hand quantity, without allowing on-hand below reserved.
- `POST /api/inventory/reservations` — reserve quantity with idempotency key and expiry duration.
- `GET /api/inventory/reservations/{reservationId}` — inspect reservation.
- `POST /api/inventory/reservations/{reservationId}/commit` — commit a reservation.
- `POST /api/inventory/reservations/{reservationId}/release` — release a reservation.

## Expiry
A scheduled worker scans due reservations and releases their reserved quantities in a transaction. Expiry is a local database operation in this phase; publishing lifecycle events is deferred to the Kafka phases.

## Scope boundary
The current reservation endpoint handles one product per reservation. A later order workflow can create one reservation per order line or introduce a multi-line reservation aggregate with all-or-nothing semantics.
