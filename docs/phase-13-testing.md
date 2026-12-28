# Phase 13 — Testing and Quality Assurance

## Test suite summary

The project now contains 45 JUnit 5 test methods across 15 test classes. Tests are distributed by service/module and cover domain rules, business services, security ownership rules, event contracts, outbox behavior, and infrastructure transports.

| Module | Coverage |
|---|---|
| Event Contracts | Required envelope fields, event version validation, immutable payload copy |
| Product Service | SKU normalization, duplicate SKU rejection, inactive category rejection |
| Inventory Service | Stock invariants, reserve/commit/release, insufficient stock, saga commit/release replay |
| Order Service | Saga state transitions, customer ownership checks, price snapshots and totals |
| Payment Service | Success/failure simulation, duplicate payment replay, mismatched replay, invalid amount |
| Auth Service | BCrypt registration, JWT login response, invalid password, PostgreSQL repository persistence |
| Messaging | Kafka broker publish/consume transport integration |
| Reliability | Existing outbox message state and retry tests |

## Test categories

### Unit tests
Fast JUnit/Mockito tests exercise domain objects and services without requiring external infrastructure.

### PostgreSQL integration test
`auth-service` uses Testcontainers PostgreSQL and `@DataJpaTest` to verify the Auth Service Flyway migration, persistence, and case-insensitive email lookup.

### Kafka integration test
`order-service` uses Testcontainers Kafka to publish and consume a message through a real Kafka broker. This validates broker connectivity and basic transport, not the entire application listener/outbox flow.

### Existing reliability and saga tests
Existing tests cover order state transitions, inventory commit/release replay, payment idempotency and outbox message state.

## Running tests

Requirements:
- JDK 21
- Maven 3.9+
- Docker Desktop or another Docker-compatible runtime for Testcontainers tests

Run all module tests:

```bash
mvn -B clean verify
```

Windows PowerShell:

```powershell
.\scripts\test-all.ps1
```

Linux/macOS:

```bash
./scripts/test-all.sh
```

Run only unit tests for a module:

```bash
mvn -pl product-service -am -Dtest=ProductServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl inventory-service -am -Dtest=StockItemTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl payment-service -am -Dtest=PaymentServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Run Testcontainers integration tests:

```bash
mvn -pl auth-service -am -Dtest=UserAccountRepositoryTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl order-service -am -Dtest=KafkaTransportIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Testcontainers tests are annotated with `disabledWithoutDocker=true`; when Docker is unavailable, JUnit skips those tests rather than failing the entire suite.

## Test reports

After `mvn verify`, inspect:
- `**/target/surefire-reports/` for JUnit XML and text reports.
- `**/target/failsafe-reports/` if a later phase adds Maven Failsafe integration-test lifecycle tests.

## Known test gaps

This phase does not yet provide:
- Full Spring Boot application-context integration tests for all six services.
- End-to-end saga tests that start all services, PostgreSQL, Kafka, Eureka and Gateway together.
- Kafka consumer retry/DLT and outbox crash-window failure-injection tests.
- Concurrent multi-threaded inventory contention tests against PostgreSQL row locks.
- Gateway WebFlux authorization tests and direct-service HTTP security tests.
- Load, stress, performance, chaos, mutation or contract compatibility tests.

These are deliberate remaining gaps. A broker transport test is not proof that the full distributed workflow works.

## Verification status for this generated archive

The current execution environment does not have Maven installed. Therefore the 45 tests have been authored but NOT executed, and Maven compilation is NOT verified. Docker/Testcontainers runtime is also NOT verified. XML/YAML parsing, Java source structural checks and ZIP integrity checks are performed during packaging only.
