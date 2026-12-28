# Phase 1 — Requirements and Architecture

## Goal
Demonstrate practical backend microservices design through a small commerce workflow. The project prioritizes service ownership, API boundaries, asynchronous communication, consistency, and failure handling.

## Service responsibilities
- Product Service: product catalogue, categories, SKU, price, product status.
- Order Service: order lifecycle, order items, and purchase-time product snapshots.
- Inventory Service: available stock, reservations, reservation expiry, commit and release.
- Payment Service: simulated payment attempts, status, and refunds.
- API Gateway: external entry point and routing.
- Service Registry: service registration and discovery.

## Data ownership
Each business service owns its schema/database. No cross-service SQL joins, shared JPA entities, or cross-database foreign keys. Product prices are copied into order item snapshots when an order is created. Inventory quantity is not stored in Product Service.

## Initial order lifecycle
1. Order Service validates product information through Product Service.
2. Order Service persists a pending order and emits an order-created event.
3. Inventory Service attempts a stock reservation.
4. Inventory reports reserved or rejected.
5. Payment Service simulates payment processing.
6. Successful payment leads to inventory commitment and order confirmation.
7. Failed payment leads to reservation release and order failure/cancellation.

## Reliability principles
Use at-least-once event delivery with idempotent business handling. Do not claim global exactly-once processing across independently committed databases. Later phases add an outbox, retries, dead-letter handling, correlation/causation identifiers, and saga compensation.

## Initial event names
- `commerce.order.created`
- `commerce.inventory.reserved`
- `commerce.inventory.rejected`
- `commerce.payment.succeeded`
- `commerce.payment.failed`
- `commerce.inventory.committed`
- `commerce.inventory.released`

## Event envelope
Events should carry `eventId`, `eventType`, `eventVersion`, `aggregateId`, `correlationId`, `causationId`, `occurredAt`, `producer`, and `payload`.

## Non-goals for the initial MVP
No real payment gateway, tax engine, shipping integration, multi-warehouse allocation, or full customer-facing storefront.
