# Phase 15 — Deployment and Documentation Hardening

## Delivery scope

Phase 15 is the final planned implementation phase. It adds a repeatable container build, a single-host Compose deployment profile, CI verification, database backup/restore scripts, a localhost-bound gateway with an Nginx TLS reverse-proxy example, and operational runbooks.

## Deployment topology

```text
Internet
  |
  v
Nginx (TLS termination, host-managed)
  |
  v
127.0.0.1:8080 -> API Gateway
  |
  +--> Auth / Product / Order / Inventory / Payment services
  |       |                  |
  |       v                  v
  |   PostgreSQL           Kafka (KRaft)
  |
  +--> Eureka Service Registry

Optional monitoring profile: Prometheus + Grafana (Tempo trace collector is always enabled)
```

Only the gateway is published, and it is bound to loopback by default. PostgreSQL, Kafka, Eureka, and application service ports are not published to the host. Grafana is also loopback-bound. Put a TLS reverse proxy in front of the gateway before remote use.

## Requirements

- Linux host or developer machine with Docker Engine and Docker Compose v2.
- 4+ CPU cores and 12 GB RAM recommended for the full stack with monitoring. An 8 GB machine should build serially and start without Prometheus/Grafana first; Docker Desktop/WSL memory limits may require running fewer services at once.
- DNS hostname and TLS certificate for any internet-facing deployment.
- A secret manager or protected deployment secret store for real deployments.

## First deployment

1. Copy `.env.deploy.example` to `.env.deploy`.
2. Generate independent, strong values for `POSTGRES_PASSWORD`, `COMMERCEFLOW_JWT_SECRET` (at least 32 random bytes), and `GRAFANA_ADMIN_PASSWORD`. On Linux, run `openssl rand -hex 32` three separate times and paste a different output into each field. Hex avoids dotenv parsing problems caused by special characters. Do not reuse local/demo secrets.
3. Keep `.env.deploy` out of Git. Restrict file permissions (`chmod 600 .env.deploy`).
4. Review Docker resource limits and host firewall rules.
5. Run `./scripts/deploy.sh` from the repository root. The script validates required placeholders, builds all seven application images serially to reduce peak memory, and starts the application stack. Monitoring is optional: run `ENABLE_MONITORING=1 ./scripts/deploy.sh` to also start Prometheus and Grafana; Tempo remains active for OTLP trace ingestion.
6. Check `docker compose --env-file .env.deploy -f docker-compose.deploy.yml ps` and inspect service logs before creating demo data.
7. Configure host Nginx using `deploy/nginx-commerceflow.conf.example`, install a valid certificate, and expose only TCP 80/443 at the host firewall. The gateway remains bound to `127.0.0.1:8080`.

Windows users can execute the equivalent Compose commands in PowerShell after copying and editing `.env.deploy`:

```powershell
Copy-Item .env.deploy.example .env.deploy
# Edit .env.deploy and replace all placeholders before continuing.
docker compose --env-file .env.deploy -f docker-compose.deploy.yml config
docker compose --parallel 1 --env-file .env.deploy -f docker-compose.deploy.yml build
docker compose --env-file .env.deploy -f docker-compose.deploy.yml up -d --wait
docker compose --env-file .env.deploy -f docker-compose.deploy.yml ps
# Optional monitoring stack:
docker compose --profile monitoring --env-file .env.deploy -f docker-compose.deploy.yml up -d prometheus grafana
```

## CI pipeline

`.github/workflows/ci.yml` runs `mvn -B clean verify` on Java 21, validates the deployment Compose model, and builds each runnable service image. Testcontainers tests run on GitHub-hosted Ubuntu runners with Docker available. CI has not been executed from this packaging environment; the first GitHub Actions run is the authoritative result.

## Operational endpoints

- Gateway: `http://127.0.0.1:8080`
- Prometheus: internal monitoring network; no host port is published in deployment Compose.
- Grafana: `http://127.0.0.1:3000` on the deployment host.
- Tempo: internal monitoring network.
- Actuator health and Prometheus endpoints are service-internal. Do not add public reverse-proxy routes to `/actuator/**`.

Use `docker compose ... logs --tail=200 <service>` and `docker compose ... ps` for first-line diagnosis. Correlate application logs using trace/correlation IDs. A green container health check only means the configured HTTP health endpoint responds; it does not prove the complete order/payment saga works.

## Database backup

Run from the repository root with the stack up:

```bash
./scripts/backup/backup-postgres.sh
```

The script produces a timestamped directory containing custom-format dumps for `auth_db`, `product_db`, `order_db`, `inventory_db`, and `payment_db`, plus a compressed archive and SHA-256 checksums. Copy backups off-host and encrypt them at rest. The included local backup is not a disaster-recovery strategy until off-host retention and restore drills are configured.

## Database restore — destructive

Restore replaces the five application databases. Stop writes, verify the backup and checksums, then run:

```bash
RESTORE_CONFIRM=YES ./scripts/backup/restore-postgres.sh backups/<timestamp>
```

The script stops application containers, drops and recreates each application database, and restores the custom-format dumps. It does not delete Docker volumes. After restore, start the stack again and run the smoke tests below. Never run this against a database you intend to preserve.

## Release and rollback procedure

1. Run CI and require successful Maven verification plus all image builds.
2. Tag the source commit and build immutable images tagged with that release identifier (`COMMERCEFLOW_TAG`).
3. Back up the databases and retain the previous image tag.
4. Deploy the new tag and wait for health checks.
5. Run the smoke tests below and inspect logs, metrics, and traces.
6. If application code is faulty, redeploy the previous image tag. Database migrations are Flyway-managed; rollback is not guaranteed to be automatic. Take a fresh backup before attempting any manual schema/data repair.

For a local rollback, set `COMMERCEFLOW_TAG` to the previous image tag in `.env.deploy`, then run Compose pull/up for that tag. The current workflow builds but does not publish images; publishing and registry credentials are deliberately left as an operator-controlled release step.

## Smoke-test checklist

1. Confirm all containers become healthy and Eureka shows all seven runnable applications (registry, gateway, auth, product, order, inventory, payment).
2. Register a customer through the gateway and log in to obtain a JWT.
3. Create a category and product using an ADMIN token; verify public product reads.
4. Initialize stock through the inventory API using an authorized token.
5. Create an order as the owning customer and verify inventory reservation and payment simulation events progress the saga.
6. Confirm successful flow reaches `CONFIRMED`; test a deterministic payment failure with a separate order and verify inventory compensation and `PAYMENT_FAILED`.
7. Confirm Prometheus targets are UP and Grafana can query service metrics.
8. Generate a request and inspect Tempo for trace context where the request path is instrumented.
9. Perform a backup and a restore rehearsal in a disposable environment, then repeat health and business smoke tests.

Use the API request/response DTOs and route security rules as implemented; do not bypass the gateway for public traffic.

## Important architecture limitations — not production HA

This Compose deployment is a single-host portfolio/demo topology. It deliberately uses one PostgreSQL container, one Kafka KRaft broker, single-instance services, local Docker volumes, and no multi-zone failover. Kafka is plaintext inside a private Docker network and PostgreSQL uses container-network credentials; host-level compromise still compromises the stack. It has no managed secrets integration, automated off-site backup retention, automated image publishing, blue/green deployment, WAF, rate limiting, or tested disaster-recovery RPO/RTO. Do not describe this as highly available or enterprise production-ready.

For a real production environment, use managed PostgreSQL with private networking and point-in-time recovery, a multi-broker secured Kafka cluster, secret-manager integration, TLS/mTLS where appropriate, hardened network policies, immutable image registry and signed artifacts, centralized logs/alerts, off-site encrypted backups, tested recovery objectives, and a staged rollout strategy.
