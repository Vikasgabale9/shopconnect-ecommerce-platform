# Phase 6 — Order Service

## Responsibility
Order Service owns order headers, order items, the order lifecycle and immutable purchase-time snapshots. It does not own catalogue data, inventory quantities or payment records.

## Order creation
The client submits one or more product UUIDs and quantities. Order Service retrieves each product from Product Service, verifies that it is active and snapshots its SKU, name and unit price. It calculates line totals and the order total using decimal arithmetic, then persists the order as `PENDING`.

The product details in an order are snapshots. A later catalogue name or price change does not rewrite historical order details.

## Initial lifecycle
- `PENDING`: order accepted and awaiting later workflow processing.
- `CONFIRMED`: successful completion state, reserved for the later event-driven workflow.
- `PAYMENT_FAILED`: payment failure terminal state, reserved for the later payment workflow.
- `CANCELLED`: cancellation state.

The current phase exposes a controlled cancellation endpoint. Confirmation and payment-failure transitions are deliberately not exposed as public arbitrary status updates; later workflow phases will drive them.

## API surface
- `POST /api/orders` — create an order.
- `GET /api/orders/{id}` — retrieve an order with item snapshots.
- `GET /api/orders` — paginated order listing, optionally filtered by status.
- `POST /api/orders/{id}/cancel` — cancel a pending order.

## Important boundary
Order creation validates catalogue data over HTTP. It does not reserve inventory in this phase. This means an order can be `PENDING` without stock being held; the later orchestration phase connects order creation to inventory reservation and compensating actions.

## Transaction note
A remote catalogue call and a local database transaction cannot be made atomically. The implementation validates product details before persisting the order, but catalogue changes can occur between validation and order persistence. The snapshot preserves the accepted price. Later phases can introduce stronger workflow guarantees and idempotent request handling.
