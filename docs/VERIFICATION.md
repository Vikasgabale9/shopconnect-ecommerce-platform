# Verification Report

## Included
- Cumulative Phases 1–8 retained
- Payment Service owns `payment_db` with a Flyway-managed payment transaction table
- `OrderCreated` carries order total, currency and customer ID; Inventory Service forwards these values only after successful stock reservation
- Payment Service consumes `InventoryReserved`, validates the payment context and persists one simulated payment per order
- Payment result is published to the success or failure Kafka topic
- Duplicate inventory outcome events reuse the matching payment transaction; mismatched replays are rejected
- Payment lookup APIs are available by order ID and payment ID
- Payment Service unit tests cover success, failure, duplicate replay, mismatched replay and invalid amount cases (included; not executed here)
- Inventory batch reservation aggregates repeated product lines, locks stock rows in stable product-ID order, and commits all-or-nothing
- Order Service consumes inventory outcomes and updates inventory workflow status
- Shared event envelope, Kafka configuration and topic definitions are reused

## Not claimed
No Maven compilation, broker startup, message delivery, database migration or end-to-end workflow test is claimed. Maven is not installed in the execution environment. ZIP integrity is checked; application compilation and runtime behavior remain to be verified.

## Phase 9 runtime acceptance checklist
1. Start PostgreSQL and Kafka; confirm `payment_db` is created by the PostgreSQL init script.
2. Start Eureka, API Gateway, Product, Inventory, Order and Payment services.
3. Ensure `commerce.inventory.reserved`, `commerce.payment.succeeded` and `commerce.payment.failed` topics exist.
4. Create an active product, initialize stock, then create an order with sufficient stock.
5. With `PAYMENT_SIMULATION_OUTCOME=SUCCESS`, confirm a payment row is stored and `PaymentSucceeded` is published.
6. Restart Payment Service with `PAYMENT_SIMULATION_OUTCOME=FAILURE`; use a new order and confirm `PaymentFailed` is published.
7. Replay the same `InventoryReserved` event and confirm no second payment row is created.
8. Query `GET /api/payments/orders/{orderId}` and `GET /api/payments/{paymentId}`.
9. Verify a replay with changed amount/customer/currency is rejected and not acknowledged.

## Phase 8 runtime acceptance checklist
1. Start PostgreSQL, Kafka, Eureka, Product Service, Inventory Service and Order Service.
2. Provision all seven Kafka topics.
3. Create an active product and initialize inventory for it.
4. Create an order with sufficient stock; confirm Order Service returns a pending order.
5. Confirm Inventory Service reserves the requested quantity.
6. Confirm Order Service changes the order to `INVENTORY_RESERVED`.
7. Create an order whose requested quantity exceeds stock; confirm no partial reservation is left behind.
8. Confirm Order Service changes the second order to `INVENTORY_REJECTED`.
9. Create an order with two lines for the same product; confirm quantities are aggregated before reservation.
10. Replay the same `OrderCreated` event and confirm the same reservation is reused rather than reserved twice.
11. Inspect logs for producer or consumer errors.
12. Remember that this phase has no outbox; a crash after order commit and before event publication can leave an order awaiting inventory processing.


## Phase 10 verification status
- Added order-side payment outcome listeners and inventory saga command publisher.
- Added inventory-side order-scoped commit/release operations with stable lock ordering and outcome events.
- Added order terminal states: `CONFIRMED`, `PAYMENT_FAILED`, `FULFILLMENT_FAILED`, and `COMPENSATION_REQUIRED`.
- Added Kafka topic definitions and added an additive Flyway V2 migration for the new order status values (the existing V1 migration is preserved).
- Added `CustomerOrderSagaTransitionTest` and `InventorySagaOperationsTest` for saga state and inventory commit/release behavior; tests are included but not executed.
- ZIP integrity check is performed at packaging time. Maven compilation, unit/integration tests, database migrations and live Kafka flow remain unverified in this environment.


## Phase 10 runtime acceptance checklist
1. Provision the four new saga topics using `infrastructure/kafka/create-topics.sh`.
2. Exercise the success path and verify order status becomes `CONFIRMED` only after `InventoryCommitted`.
3. Exercise the payment-failure path and verify reservations are released before `PAYMENT_FAILED`.
4. Force a reservation-expiry-before-commit case and verify `FULFILLMENT_FAILED` is visible, with active holds released where possible.
5. Replay commit and release commands and verify idempotent inventory state.
6. Verify Kafka publish failures do not get acknowledged as business failures.


## Phase 11 implementation checks
- Added per-service `event_outbox` and `event_inbox` persistence.
- Order creation persists `OrderCreated` into the outbox inside the same transaction as the order.
- Order saga commands, Payment outcomes and Inventory outcomes use the outbox instead of direct publisher sends.
- Outbox relay claims due rows with PostgreSQL `FOR UPDATE SKIP LOCKED`, uses bounded exponential backoff and retains terminal `DEAD` rows.
- Consumer listeners record processed event IDs and suppress duplicates.
- Listener factories retry failed records and publish exhausted records to `<topic>.DLT`.
- DLT topics and operational SQL recovery steps are documented.
- No Maven executable or Docker engine is available here. Maven compilation, unit tests, PostgreSQL migrations, Kafka retries, DLT routing, and end-to-end failure injection are NOT verified.


## Phase 12 implementation checks
- Auth Service module, account entity/repository, registration/login DTOs, BCrypt encoder, JWT issuer and Flyway schema added.
- Gateway validates JWTs and applies route-level role rules.
- Product, Order, Inventory and Payment services independently validate JWTs and enforce route-level authorization.
- Product mutation methods require ADMIN; reads remain public.
- Shared JWT secret is environment-configured with a 32-byte minimum.
- Maven compilation, unit tests, DB migration, JWT integration, Gateway routing and direct-service authorization are NOT runtime-verified.

- Admin role provisioning is intentionally an operator-controlled database action; public self-registration can only create CUSTOMER accounts.


## Phase 13 implementation checks
- 45 JUnit 5 test methods across 15 test classes are present in the project.
- Added PostgreSQL Testcontainers integration test for Auth Service persistence and Flyway schema.
- Added Kafka Testcontainers integration test for broker publish/consume.
- Added service-level unit tests for Product, Inventory, Order, Auth, event contracts and existing Payment/reliability behavior.
- Added `scripts/test-all.sh` and `scripts/test-all.ps1`.
- Maven is not installed in this environment; tests and compilation were NOT executed. Docker/Testcontainers execution was NOT verified.


## Phase 14 static checks
- Added Prometheus, Grafana and Tempo configuration plus Compose services.
- Added Actuator metrics/health/tracing configuration to all seven runnable applications.
- Added HTTP correlation ID filters to Gateway and five servlet services.
- Runtime status: Maven build, Docker startup, Prometheus scrape, Grafana dashboard, Tempo ingestion and trace propagation are not verified in this environment.

## Phase 15 static checks
- Added multi-stage Docker build definition for the seven runnable service modules and configured Spring Boot executable JAR repackaging in the Maven parent plugin management.
- Added a separate deployment Compose file with health checks, private internal service network, loopback-only gateway/Grafana publication and a monitoring profile.
- Added GitHub Actions workflow for Java 21 Maven verification, Compose model validation and seven service image builds.
- Added deployment/stop scripts, PostgreSQL per-database backup and destructive restore scripts, Nginx TLS reverse-proxy example and deployment runbook.
- YAML parsing and XML parsing are checked in the final packaging pass. Shell scripts are syntax-checked where Bash is available.
- Not verified here: Maven package/test execution, Dockerfile builds, `docker compose config` using the Docker Compose parser, container startup, health checks, Kafka/Eureka connectivity, Nginx/TLS setup, backup/restore execution, GitHub Actions, or full business-flow smoke tests. Docker and Maven are not installed in this environment.
