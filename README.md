# ShopConnect

### Event-Driven E-Commerce Microservices Platform

ShopConnect is a backend-focused e-commerce platform built with Java 21,
Spring Boot, Spring Cloud, PostgreSQL, Apache Kafka, and React. It uses
independently deployable services to manage the product catalogue,
customer authentication, inventory reservations, order lifecycle, and
simulated payment processing.

The project demonstrates distributed-system patterns used in commerce
workflows, including event-driven communication, saga orchestration,
transactional outbox/inbox processing, idempotent consumers, retries,
and dead-letter handling.

> **Project scope:** This repository is a portfolio/demo implementation.
> Payment processing is simulated; no real payment provider is
> connected. The Docker Compose deployment is a single-host demo setup,
> not a highly available production deployment.

## Contents

-   [Architecture](#architecture)
-   [Services](#services)
-   [Technology Stack](#technology-stack)
-   [Key Features](#key-features)
-   [Order Processing Workflow](#order-processing-workflow)
-   [Security](#security)
-   [Observability](#observability)
-   [Prerequisites](#prerequisites)
-   [Local Setup](#local-setup)
-   [Running the Frontend](#running-the-frontend)
-   [Testing](#testing)
-   [Deployment](#deployment)
-   [Repository Structure](#repository-structure)
-   [Engineering Notes](#engineering-notes)
-   [Documentation](#documentation)
-   [Author](#author)

## Architecture

ShopConnect follows a microservices architecture. The API Gateway is the
client-facing entry point, Eureka provides service discovery, business
services own their persistence, and Kafka carries asynchronous workflow
events.

``` mermaid
flowchart TB
    U[Customer] --> FE[React Frontend]
    FE --> GW[Spring Cloud API Gateway]
    GW --> AUTH[Auth Service]
    GW --> PROD[Product Service]
    GW --> ORD[Order Service]
    GW --> INV[Inventory Service]
    GW --> PAY[Payment Service]

    REG[Eureka Service Registry]
    GW -. discovery .-> REG
    AUTH -. register .-> REG
    PROD -. register .-> REG
    ORD -. register .-> REG
    INV -. register .-> REG
    PAY -. register .-> REG

    ORD <--> K[Apache Kafka]
    INV <--> K
    PAY <--> K

    AUTH --> ADB[(auth_db)]
    PROD --> PDB[(product_db)]
    ORD --> ODB[(order_db)]
    INV --> IDB[(inventory_db)]
    PAY --> PAYDB[(payment_db)]
```

Business services communicate synchronously over HTTP where
request/response validation is needed and asynchronously through Kafka
for order workflow events. Each business service owns its database;
services do not directly access another service's database or share
persistence entities.

## Services

  -----------------------------------------------------------------------
  Module                              Responsibility
  ----------------------------------- -----------------------------------
  `service-registry`                  Eureka service registry

  `api-gateway`                       Spring Cloud Gateway and
                                      centralized request
                                      routing/security

  `auth-service`                      Customer authentication, password
                                      hashing, and JWT issuance

  `product-service`                   Product catalogue and category APIs

  `inventory-service`                 Stock management and reservation
                                      lifecycle

  `order-service`                     Order creation, order state, saga
                                      coordination, and price snapshots

  `payment-service`                   Simulated payment processing and
                                      payment outcome events

  `event-contracts`                   Transport-level event envelope and
                                      event names

  `frontend`                          React customer-facing storefront
  -----------------------------------------------------------------------

## Technology Stack

**Backend:** Java 21, Spring Boot, Spring Cloud Gateway, Spring Cloud
Netflix Eureka, Spring Data JPA/Hibernate, Maven multi-module build.

**Frontend:** React, TypeScript, Vite, React Router, TanStack Query,
Zustand, Tailwind CSS.

**Infrastructure and data:** PostgreSQL, Apache Kafka, Docker, Docker
Compose, Testcontainers.

**Observability and quality:** Spring Boot Actuator, Prometheus,
Grafana, Grafana Tempo, OpenTelemetry, JUnit 5.

## Key Features

-   Product and category catalogue APIs.
-   Customer registration and login through a dedicated authentication
    service.
-   BCrypt password hashing and short-lived JWT access tokens.
-   Gateway authorization and JWT validation in business services.
-   Order creation with catalogue validation and purchase-time price
    snapshots.
-   Inventory reservation with all-or-nothing handling across an order's
    distinct products.
-   Kafka-based asynchronous order, inventory, and payment events.
-   Saga orchestration to coordinate payment outcomes and inventory
    commit/release.
-   Transactional outbox and inbox patterns for durable event
    publication and deduplication.
-   Bounded retries and dead-letter topics for failed Kafka listener
    records.
-   Health endpoints, metrics, and distributed tracing instrumentation.
-   Docker-based local infrastructure and a single-host deployment
    Compose configuration.

## Order Processing Workflow

1.  The customer submits an order through the frontend and API Gateway.
2.  The Order Service validates catalogue information and stores the
    order with price snapshots.
3.  The Order Service writes an `OrderCreated` event to its
    transactional outbox.
4.  The outbox relay publishes the event to Kafka.
5.  The Inventory Service consumes the event and attempts an
    all-or-nothing reservation for the order's distinct products.
6.  Inventory publishes its outcome through its own outbox.
7.  After a successful reservation, the Payment Service creates one
    simulated payment record for the order and publishes a success or
    failure outcome.
8.  The Order Service coordinates the saga:
    -   On payment success, it requests inventory finalization. The
        order becomes `CONFIRMED` after the inventory commit succeeds.
    -   On payment failure, it requests inventory release. The order
        advances to `PAYMENT_FAILED` after the release succeeds.
9.  Operationally significant failures can be represented by states such
    as `FULFILLMENT_FAILED` and `COMPENSATION_REQUIRED`.

### Delivery and consistency model

Kafka delivery is **at least once**. Consumers use event identifiers and
inbox records to deduplicate processing. The outbox/inbox design
improves durability across database and message-broker boundaries, but
the system does not claim global exactly-once delivery.

### Simulated payments

No real payment gateway is integrated. The payment service supports
deterministic demo outcomes using:

``` env
PAYMENT_SIMULATION_OUTCOME=SUCCESS
```

or:

``` env
PAYMENT_SIMULATION_OUTCOME=FAILURE
```

Configure this value for the Payment Service before starting it.

## Security

-   Passwords are hashed using BCrypt.
-   The Auth Service issues short-lived JWT access tokens.
-   The API Gateway applies authorization rules.
-   Business services independently validate JWTs.
-   A shared JWT signing secret must be configured consistently across
    services.

The environment variable currently used by the services is
`COMMERCEFLOW_JWT_SECRET`. It is retained as an internal configuration
key; the public-facing project name is ShopConnect. The fallback secret
is for local development only and must never be used in a deployed
environment.

See [`docs/phase-12-security.md`](docs/phase-12-security.md) before
configuring authentication or deploying.

## Observability

The project includes Actuator health and Prometheus metrics endpoints,
with Prometheus, Grafana, and Tempo available in the local Compose
stack.

  Tool         Local URL
  ------------ -----------------------
  Prometheus   http://localhost:9090
  Grafana      http://localhost:3000
  Tempo        http://localhost:3200

Start the monitoring services with:

``` bash
docker compose up -d prometheus tempo grafana
```

Each Spring Boot service exposes health and Prometheus metrics endpoints
through Actuator. Review
[`docs/phase-14-observability.md`](docs/phase-14-observability.md) for
setup details and limitations. Replace placeholder credentials before
exposing monitoring endpoints beyond a trusted local environment.

## Prerequisites

-   JDK 21
-   Maven 3.9 or later
-   Docker Engine or Docker Desktop
-   Docker Compose plugin
-   Node.js and npm (for the frontend)

Docker is required for the infrastructure stack and Testcontainers
integration tests.

## Local Setup

### 1. Clone the repository

``` bash
git clone https://github.com/Vikasgabale9/shopconnect-ecommerce-platform.git
cd shopconnect-ecommerce-platform
```

### 2. Configure environment variables

``` bash
cp .env.example .env
```

Open `.env` and replace the example values with local credentials and a
strong development JWT secret. Do not commit `.env` or real secrets.

### 3. Start infrastructure

Review `docker-compose.yml` and the variables required by
`.env.example`, then start the Compose stack:

``` bash
docker compose up -d
docker compose ps
```

### 4. Build and verify backend modules

From the repository root:

``` bash
mvn clean verify
```

Docker must be available for Testcontainers-based tests.

### 5. Start or inspect individual services

The service registry should be available before dependent services
register with Eureka. Ensure PostgreSQL and Kafka are healthy before
testing business services. Use the module configuration and phase
documentation for service-specific startup details.

> A running container does not necessarily mean the application is
> ready. Check health status and logs before testing API calls.

## Running the Frontend

The frontend source is in `frontend/`.

``` bash
cd frontend
npm install
npm run dev
```

Vite prints the development URL in the terminal (normally
`http://localhost:5173`).

Create a production build with:

``` bash
npm run build
```

The frontend API base URL is configured in the frontend environment and
`frontend/src/api.ts`. If using the Vite development proxy, ensure its
target points to the API Gateway.

## Testing

Run the complete backend verification from the repository root:

``` bash
mvn -B clean verify
```

The test suite includes JUnit 5 service tests and Testcontainers-based
PostgreSQL/Kafka integration tests. Docker is required for the
integration tests.

For phase-specific coverage and known gaps, see
[`docs/phase-13-testing.md`](docs/phase-13-testing.md) and
[`QA-AUDIT-REPORT.md`](QA-AUDIT-REPORT.md).

## Deployment

The repository includes a multi-stage Dockerfile and a separate
single-host deployment Compose configuration.

1.  Read [`docs/phase-15-deployment.md`](docs/phase-15-deployment.md).
2.  Copy `.env.deploy.example` to `.env.deploy`.
3.  Replace every placeholder, including database credentials and JWT
    secrets.
4.  Review exposed ports, network bindings, volumes, and resource
    requirements.
5.  Run:

``` bash
./scripts/deploy.sh
```

To include monitoring:

``` bash
ENABLE_MONITORING=1 ./scripts/deploy.sh
```

This deployment is intended for a single-host portfolio/demo
environment. It uses single-instance PostgreSQL and Kafka with local
volumes. It is not a highly available production architecture.
Production deployment requires managed or highly available data
services, secrets management, TLS, network hardening, off-host backups,
alerting, and tested disaster recovery.

## Repository Structure

``` text
shopconnect-ecommerce-platform/
├── api-gateway/
├── auth-service/
├── deploy/
├── docs/
├── event-contracts/
├── frontend/
├── infrastructure/
├── inventory-service/
├── order-service/
├── payment-service/
├── product-service/
├── scripts/
├── service-registry/
├── .github/
├── Dockerfile
├── docker-compose.yml
├── docker-compose.deploy.yml
├── .env.example
├── .env.deploy.example
├── pom.xml
└── README.md
```

## Engineering Notes

-   Each business service owns its database.
-   Cross-service database access is intentionally avoided.
-   HTTP is used for synchronous catalogue validation; Kafka is used for
    asynchronous workflow events.
-   Transactional outbox records bridge local database transactions and
    event publication.
-   Inbox records and event identifiers support idempotent consumer
    handling.
-   Retry and dead-letter handling are part of the recovery model.
-   Payment processing is simulated and must not be represented as a
    live payment integration.
-   At-least-once event delivery must not be described as global
    exactly-once processing.

## Documentation

The `docs/` directory contains phase-specific architecture,
implementation, testing, security, reliability, observability, and
deployment documentation. The project phases cover architecture, Maven
foundation, service discovery, catalogue APIs, inventory, orders, Kafka,
saga orchestration, reliability, security, testing, observability, and
deployment.

## Author

**Vikas Gabale**

-   GitHub: [@Vikasgabale9](https://github.com/Vikasgabale9)
-   Repository:
    [ShopConnect](https://github.com/Vikasgabale9/shopconnect-ecommerce-platform)
-   Portfolio: [vikasgabale.in](https://vikasgabale.in)

------------------------------------------------------------------------

If you find a bug or have a suggestion, open an issue in the repository.
