# CommerceFlow — Cumulative Phase Manifest

| Phase | Scope | Delivery status |
|---|---|---|
| 1 | Requirements, service boundaries, data ownership and lifecycle design | Documentation included |
| 2 | Maven foundation and local infrastructure | Included; runtime verification pending |
| 3 | Eureka registry and API Gateway | Included; runtime verification pending |
| 4 | Product and Category APIs | Included; build/runtime verification pending |
| 5 | Inventory stock, adjustments, reservations, commit/release and expiry | Included; build/runtime verification pending |
| 6 | Order Service, catalogue validation, snapshots and lifecycle | Included; build/runtime verification pending |
| 7 | Shared event envelope, Kafka configuration and topic definitions | Included; build/runtime verification pending |
| 8 | OrderCreated → all-or-nothing inventory reservation → inventory outcome → order state update | Implementation included; build/runtime verification pending |
| 9 | Simulated Payment Service, payment persistence, InventoryReserved consumer and payment outcome events | Implementation included; build/runtime verification pending |
| 10 | Payment outcome orchestration, inventory commit/release commands, compensation outcomes and order terminal states | Implementation included; build/runtime verification pending |
| 11 | Outbox, inbox/idempotency hardening, retries and failure recovery | Included; runtime verification pending |
| 12 | Security | Included; runtime verification pending |
| 13 | Testing | Test suite authored; execution pending |
| 14 | Monitoring and observability | Included; runtime verification pending |
| 15 | Deployment and documentation hardening | Implementation included; build, CI and runtime deployment pending verification |

Every later ZIP retains all previous phases. A phase is not technically verified until build and runtime checks pass.

## Phase 11 — Reliability and Failure Recovery
- Transactional outbox tables and scheduled Kafka relay in Order, Inventory and Payment services.
- Durable consumer inbox tables and event UUID replay checks.
- Bounded listener retries and per-topic dead-letter topics.
- Outbox exponential backoff, dead state and SQL recovery runbook.

## Phase 12 — Security
- Added Auth Service and customer registration/login.
- Added BCrypt password hashing and HS256 JWT issuance.
- Added API Gateway route authorization and JWT validation.
- Added independent JWT validation and role-based authorization to business services.
- Added environment-driven JWT secret and auth database migration.

## Phase 13 — Testing and Quality Assurance
- Added product-service unit tests for SKU normalization, duplicates and inactive categories.
- Added inventory stock invariant tests.
- Added order customer ownership and purchase-time snapshot tests.
- Added event envelope validation tests.
- Added Auth Service PostgreSQL Testcontainers repository/migration test.
- Added Kafka Testcontainers publish/consume transport integration test.
- Consolidated test execution scripts and documented known test gaps.

## Phase 14 — Monitoring and Observability
- Prometheus metrics endpoint and standard Micrometer metrics across all runnable Spring Boot applications.
- Health/liveness/readiness probes and service application tags.
- OpenTelemetry tracing bridge with OTLP export and configurable sampling.
- HTTP correlation ID propagation from Gateway to servlet services and MDC logging context.
- Kafka observations enabled for Order, Inventory and Payment.
- Prometheus, Grafana and Tempo Compose stack with provisioned data sources and overview dashboard.

## Phase 15 — Deployment and Final Handoff
- Added a multi-stage Java 21 Dockerfile for all seven runnable Spring Boot modules.
- Bound Spring Boot executable JAR repackaging in Maven plugin management for runnable modules.
- Added a separate deployment Compose stack with private application network, health checks, PostgreSQL, Kafka, Eureka, Gateway, business services, and Prometheus/Grafana monitoring profile with an always-on Tempo trace collector.
- Published only the loopback-bound API Gateway and Grafana ports; included an Nginx TLS reverse-proxy example.
- Added GitHub Actions Maven/Testcontainers verification, Compose validation and per-service image builds.
- Added deploy/stop scripts, per-database PostgreSQL backup/restore scripts, checksum generation and restore safeguards.
- Added deployment, release/rollback, smoke-test, backup/restore and production-limitations documentation.
