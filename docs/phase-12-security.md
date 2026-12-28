# Phase 12 — Security

## Authentication
- Added an Auth Service on port 8085.
- `POST /api/auth/register` creates CUSTOMER accounts only.
- `POST /api/auth/login` verifies BCrypt password hashes and issues 15-minute HS256 JWT access tokens.
- Tokens contain `sub`, `uid`, `roles`, `iat`, `exp`, and issuer claims. The login response returns `userId` so a customer can submit the matching `customerId` when creating an order.
- There is no public endpoint to assign ADMIN or INTERNAL roles. Provision privileged roles through a controlled database/admin bootstrap process. For a local demo, register a known account, then promote it through a direct, audited database operation:

```sql
UPDATE user_accounts
SET role = 'ADMIN'
WHERE email = LOWER('admin@example.com');
```

Do not expose role assignment through public registration or login APIs. In a shared environment, perform this operation only through an approved administrative procedure.

## Authorization
- API Gateway validates JWTs and applies route-level authorization.
- Every business service independently validates JWT signatures and expiry.
- Product/category reads are public; write operations require ADMIN.
- Order APIs require CUSTOMER, ADMIN, or INTERNAL.
- Inventory and payment APIs require ADMIN or INTERNAL.
- Health/info actuator endpoints are public; other actuator endpoints are not exposed.

## Passwords and secrets
- Passwords are hashed with BCrypt cost 12.
- JWT secret is injected using `COMMERCEFLOW_JWT_SECRET`; minimum 32 bytes.
- Do not commit `.env` files or production secrets. Rotate the shared HMAC secret with a coordinated rollout.
- Use a secret manager in hosted environments. Shared HMAC keys imply every verifier holding the key can also mint tokens; asymmetric signing and JWKS are recommended before production.

## Service-to-service
- The Order Service catalogue lookup only reads public product data in this phase.
- Kafka consumers are authenticated by the Kafka broker configuration (not enabled in this local PLAINTEXT development compose profile). Production Kafka must use TLS and SASL/SCRAM or workload identity with topic ACLs.
- Internal JWT role exists for controlled internal callers; no general-purpose token minting endpoint is exposed.

## Limitations
- No refresh token, logout/revocation list, MFA, email verification, password reset, rate limiting, account lockout, admin UI, asymmetric key rotation or audit trail in this phase.
- Registration is intentionally CUSTOMER-only.
- Gateway and service security configurations are implemented but runtime behavior has not been verified.
- Local fallback JWT secret is for local development only and must never be used in a deployed environment.

## Runtime verification
1. Set one strong `COMMERCEFLOW_JWT_SECRET` in the environment used by Gateway, Auth, and all business services.
2. Ensure `auth_db` is created and start Auth Service; verify Flyway migration.
3. Register a customer; verify stored password starts with a BCrypt hash prefix and is not plaintext.
4. Login; verify JWT expiry and role claim.
5. Call protected order endpoints without a token (expect 401), with a customer token (expect authorized), and with an expired/invalid token (expect 401).
6. Attempt inventory/payment operations as CUSTOMER (expect 403); verify ADMIN/INTERNAL policy with properly provisioned test accounts.
7. Call a business service directly, bypassing Gateway, and verify the same authorization rules apply.
8. Verify public product GETs and protected product mutations.


## API smoke-test examples

Register a customer:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"customer@example.com","password":"correct-horse-battery"}'
```

Login and capture the access token and userId from the response:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"customer@example.com","password":"correct-horse-battery"}'
```

Call an authenticated order endpoint:

```bash
curl http://localhost:8080/api/orders \
  -H 'Authorization: Bearer <ACCESS_TOKEN>'
```

A customer must use the `userId` returned by login as `customerId` in the create-order request. Never accept a client-supplied customer ID without comparing it to the authenticated token identity.
