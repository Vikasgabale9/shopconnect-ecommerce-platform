# Phase 7 — Kafka Foundation and Event Contracts

## Purpose
Introduce a common event envelope and Kafka infrastructure without yet coupling the order, inventory and payment business workflows. Actual order-to-inventory-to-payment choreography is Phase 8 and later.

## Shared contract
The `event-contracts` module contains:
- `CommerceEvent`: event ID, type, version, aggregate ID, correlation ID, causation ID, occurrence timestamp, producer and payload.
- `EventTypes`: canonical event type names.

This module contains transport contracts only. It must not contain JPA entities, repositories, or service business logic.

## Topic names
- `commerce.order.created`
- `commerce.inventory.reserved`
- `commerce.inventory.rejected`
- `commerce.payment.succeeded`
- `commerce.payment.failed`
- `commerce.inventory.committed`
- `commerce.inventory.released`

## Kafka setup
The local broker runs in KRaft mode. Topic creation is explicit through the included topic-provisioning script. Producer and consumer settings use JSON serialization/deserialization and trusted package configuration is constrained to the CommerceFlow event contract package.

## Delivery semantics
The project uses at-least-once delivery with idempotent business processing. Kafka producer idempotence reduces duplicate writes from producer retries, but it does not make database updates and Kafka publication globally atomic. Later phases introduce an outbox and idempotent consumers.

## Scope boundary
No service publishes or consumes business workflow events in this phase. The event types, topic definitions and configuration are the foundation for subsequent phases.
