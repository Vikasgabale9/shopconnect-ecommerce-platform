# CommerceFlow — Event-Driven E-Commerce Microservices Platform

Backend-focused microservices portfolio project.

## Cumulative phases
- Phase 1: architecture and requirements
- Phase 2: Maven multi-module foundation and local infrastructure
- Phase 3: Eureka service registry and API Gateway
- Phase 4: Product and Category APIs
- Phase 5: Inventory stock and reservation lifecycle
- Phase 6: Order Service with catalogue validation and price snapshots
- Phase 7: Kafka event contracts and broker foundation
- Phase 8: event-driven order-to-inventory reservation workflow
- Phase 9: simulated payment processing and payment outcome events
- Phase 10: order saga orchestration and inventory compensation
- Phase 11: transactional outbox/inbox, retries and dead-letter handling
- Phase 12: customer authentication, JWT and service authorization
- Phase 13: unit and Testcontainers integration test coverage
- Phase 14: metrics, health probes, tracing, Prometheus, Grafana and Tempo
- Phase 15: container images, deployment Compose stack, CI, backups and operational runbooks

## Services
- `service-registry`: Eureka server
- `api-gateway`: Spring Cloud Gateway
- `product-service`: catalogue and categories
- `inventory-service`: stock and reservations
- `order-service`: orders and order lifecycle
- `payment-service`: simulated payment processing and payment queries
- `event-contracts`: transport-only event envelope and event names

Each business service owns its database. Cross-service communication uses HTTP for catalogue validation and Kafka for workflow events. No cross-service database access or shared persistence entities.

## Requirements
Java 21, Maven 3.9+, Docker Compose.

Copy `.env.example` to `.env` and change local credentials. Never commit real credentials.

## Current workflow boundary
Order creation writes `OrderCreated` to the Order Service transactional outbox. The relay publishes it to Kafka; Inventory consumes it and performs an all-or-nothing reservation across the order's distinct products. Inventory and Payment outcomes are persisted through outboxes and deduplicated through consumer inboxes. The saga commits or releases inventory and advances the order lifecycle. Delivery is at-least-once with idempotent handling; do not describe the system as globally exactly-once. See Phases 10–11 for failure and recovery semantics.


## Phase 9 — Simulated payments
The Payment Service consumes successful inventory reservation events, persists a single simulated payment per order in `payment_db`, and publishes a payment success/failure event. Set `PAYMENT_SIMULATION_OUTCOME=SUCCESS` or `FAILURE` before starting Payment Service to select the deterministic demo result. No real payment provider is integrated. See `docs/phase-9-payment-service.md`.


## Phase 10 — Saga orchestration
Phase 10 coordinates payment outcomes with inventory finalization. Successful payment requests an atomic inventory commit before the order becomes `CONFIRMED`. Failed payment requests an atomic inventory release before the order becomes `PAYMENT_FAILED`. Explicit `FULFILLMENT_FAILED` and `COMPENSATION_REQUIRED` states expose cases requiring operational intervention. See `docs/phase-10-saga-orchestration.md`.


## Reliability and recovery (Phase 11)
Order, Inventory and Payment now use database-backed outboxes and inboxes. Kafka publication is retried from durable outbox rows; consumers deduplicate by event UUID. Failed listener records are routed to per-topic DLT topics after bounded retries. See `docs/phase-11-reliability-recovery.md` for semantics, limitations, and recovery SQL.


## Security (Phase 12)
CommerceFlow now includes a dedicated Auth Service, BCrypt password hashing, short-lived JWT access tokens, Gateway authorization and independent JWT validation in each business service. Configure `COMMERCEFLOW_JWT_SECRET` identically across services. Read `docs/phase-12-security.md` before running. The fallback secret is local-only.


## Testing and quality assurance (Phase 13)
The repository contains 45 JUnit 5 test methods across 15 test classes, including service unit tests, a PostgreSQL Testcontainers repository test, and a Kafka Testcontainers transport test. Run `mvn -B clean verify` with JDK 21/Maven 3.9+; Docker is required for Testcontainers tests. See `docs/phase-13-testing.md` for coverage, commands, reports and remaining gaps.


## Observability (Phase 14)
Local monitoring stack: `docker compose up -d prometheus tempo grafana`. Prometheus: `http://localhost:9090`; Grafana: `http://localhost:3000`; Tempo: `http://localhost:3200`. Each Spring Boot service exposes `/actuator/health` and `/actuator/prometheus`. See [`docs/phase-14-observability.md`](docs/phase-14-observability.md) for setup, correlation IDs, tracing and security limitations. Replace all placeholder credentials before any network exposure.

## Phase 15 — Deployment and final project handoff

The final planned phase adds a multi-stage Java 21 container build (`Dockerfile`), a single-host deployment stack (`docker-compose.deploy.yml`), an example environment file (`.env.deploy.example`), CI (`.github/workflows/ci.yml`), database backup/restore scripts, and deployment/operations documentation. The Maven reactor now binds Spring Boot's `repackage` goal so service modules produce executable Boot JARs for the container runtime.

Read [`docs/phase-15-deployment.md`](docs/phase-15-deployment.md) before deploying. Copy `.env.deploy.example` to `.env.deploy`, replace every placeholder, and run `./scripts/deploy.sh` (serial image builds; use `ENABLE_MONITORING=1` to add Prometheus/Grafana). The gateway and Grafana are loopback-bound; configure a TLS reverse proxy before remote access. Never commit `.env.deploy`.

**Deployment caveat:** Docker Compose here is a single-host portfolio/demo deployment, not a highly available production system. It uses single-instance PostgreSQL/Kafka and local volumes. Production use requires managed/HA data services, secrets management, TLS/network hardening, off-host backups, alerting, and tested disaster recovery.
