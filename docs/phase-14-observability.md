# Phase 14 — Monitoring and Observability

## Delivered
- Prometheus registry and Actuator Prometheus/metrics endpoints on the seven runnable Spring Boot applications.
- Health, liveness and readiness probes; health details are hidden.
- Application metric tags for service-level dashboards. Standard Spring/Micrometer HTTP, JVM, process, datasource and Kafka metrics are exposed where the underlying integration is present.
- OpenTelemetry Micrometer tracing bridge and OTLP exporter configuration with configurable sampling (10% by default).
- Gateway correlation ID generation/validation and propagation; servlet-service correlation ID filters echo `X-Correlation-Id` and put it in SLF4J MDC.
- Kafka template and listener observation enabled in Order, Inventory and Payment services. Existing `CommerceEvent.correlationId` and `causationId` remain the business-event correlation contract.
- Docker Compose services for Prometheus, Grafana and Tempo; provisioned Prometheus/Tempo data sources and an overview dashboard.

## Local startup
1. Copy `.env.example` to `.env`; replace every default password/secret before exposing ports beyond localhost.
2. Start infrastructure: `docker compose up -d postgres kafka prometheus tempo grafana`.
3. Start Eureka and all application services locally (or use the existing run workflow).
4. Open Prometheus at `http://localhost:9090`, Grafana at `http://localhost:3000` (default local admin password is deliberately a placeholder), and Tempo at `http://localhost:3200`.
5. Verify each service at `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`, and `/actuator/prometheus`.
6. Send a request with `X-Correlation-Id: demo-123`; confirm the response returns the same safe ID. Invalid/oversized IDs are replaced.

## Security and operations notes
- Actuator endpoints are exposed on each service's application port. Health and Prometheus endpoints are intentionally unauthenticated for local probes/scraping. Do not publish these service ports to untrusted networks. Restrict them to the monitoring network/firewall in non-local environments; Phase 15 deployment hardening must separate management traffic and credentials.
- Prometheus scrapes host-run applications via `host.docker.internal`; Linux Docker Engine support for this alias depends on Compose's `host-gateway` support.
- OTLP endpoint is configured for local Tempo. Set `OTEL_EXPORTER_OTLP_ENDPOINT` to the collector endpoint in other environments.
- Trace sampling is probabilistic, not a guarantee every request is retained. Avoid putting PII, tokens, payment credentials or request bodies in spans/logs.
- Correlation ID is a diagnostic identifier, not an authentication/authorization credential.
- Correlation ID is propagated through HTTP gateway hops. Kafka observations are enabled, but end-to-end trace context propagation across every manually-created event/outbox relay has not been runtime-proven; the existing event correlation/causation IDs remain the reliable business-level linkage.
- The dashboard is a starter operational view, not a production SLO dashboard. Custom order/inventory/payment business counters, alert rules, retention sizing, secured Grafana, and alert routing remain follow-up work.

## Verification status
Static configuration and archive checks are performed for this delivery. Maven compilation, container startup, scrape success, trace export, dashboard rendering and end-to-end correlation have not been executed in this environment; do not treat configuration presence as runtime proof.
