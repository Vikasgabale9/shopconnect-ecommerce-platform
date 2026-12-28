# CommerceFlow React Frontend — Strict QA Audit

Audit basis:
- Backend: `CommerceFlow-Phase1-to-15(2).zip` (Java controllers, DTO records, gateway security, service configuration and order workflow).
- Frontend: `CommerceFlow-with-React-Frontend.zip`.
- Corrected files are included in this archive. The backend's gateway CORS allowlist is retained in this combined release.

## 1. Verdict

| Area | Verdict after corrections | Evidence / limitation |
|---|---|---|
| API contracts and DTOs | PASS for implemented customer endpoints | `frontend/src/api.ts`, `frontend/src/types.ts`; paths, methods, query names and payloads match the inspected controllers/records. |
| Authentication, session and CORS | PARTIAL | JWT bearer flow and stale-session handling corrected. Original backend had no CORS configuration; this combined archive adds gateway CORS. Deployment must set the exact frontend origin. |
| End-to-end flows | PARTIAL | Local cart, order creation and order-status polling are implemented. No customer cart merge, stock lookup, shipping address, customer payment read or external payment provider exists in backend. Runtime integration has not been executed. |
| Brutalist design | PASS for scanned constraints | Zero banned rounded/shadow/backdrop-blur/gradient classes; palette use restricted to the requested tokens, with orange limited to purchase CTAs and active filter state. Product imagery remains typographic because the DTO has no image field. |
| Build, TypeScript and completeness | PARTIAL | TS/TSX syntax parsed successfully and strict no-unused issues from the prior source were corrected. `npm install` timed out; dependency-backed `tsc -b` and Vite production build could not be run. No frontend test suite is present. |

Overall: **PARTIAL — source corrections are applied, but dependency installation, production build, browser testing and live backend integration remain unverified.**

## 2. Exact backend API contract

All browser calls must go through API Gateway `http://localhost:8080` and retain the `/api` prefix. The frontend's local Vite proxy maps `/api` to that gateway.

### Authentication

| Method | Path | Request | Response | Access |
|---|---|---|---|---|
| POST | `/api/auth/register` | `{ email: string, password: string }`; email nonblank/email/max 254; password 12–72 chars | `{ message: string }` (201) | Public |
| POST | `/api/auth/login` | `{ email: string, password: string }` | `{ accessToken, tokenType, expiresAt, userId, role }` | Public |

JWT is stateless HS256. Browser sends `Authorization: Bearer <accessToken>`. Default access-token TTL is 900 seconds. There is no refresh-token or cookie endpoint.

### Customer catalogue

| Method | Path | Query / path parameters | Response | Access |
|---|---|---|---|---|
| GET | `/api/products` | Optional `keyword`, `categoryId` (UUID), `status` (default ACTIVE); Spring pageable `page`, `size`, `sort` | Spring `Page<ProductResponse>` | Public |
| GET | `/api/products/{id}` | `id` UUID | `ProductResponse` | Public |
| GET | `/api/categories` | None | `CategoryResponse[]` | Public |
| GET | `/api/categories/{id}` | `id` UUID | `CategoryResponse` | Public |

`ProductResponse`: `id`, `sku`, `name`, `description`, `price` (BigDecimal JSON number), `status`, `categoryId`, `categoryName`, `createdAt`, `updatedAt`.

`CategoryResponse`: `id`, `name`, `slug`, `description`, `active`, `createdAt`, `updatedAt`.

Spring Page fields used by the UI: `content`, `totalElements`, `totalPages`, `number`, `size`, `first`, `last`. The backend also returns the other standard Spring Page metadata.

### Orders

| Method | Path | Query / path parameters | Request / response | Access |
|---|---|---|---|---|
| POST | `/api/orders` | None | Request `{ customerId: UUID, items: [{ productId: UUID, quantity: integer }] }`; response `OrderResponse` (201) | CUSTOMER, ADMIN, INTERNAL |
| GET | `/api/orders` | Optional `status`; pageable `page`, `size`, `sort` (default size 20, createdAt DESC) | Spring `Page<OrderResponse>` | CUSTOMER, ADMIN, INTERNAL |
| GET | `/api/orders/{id}` | `id` UUID | `OrderResponse` | CUSTOMER, ADMIN, INTERNAL; customer ownership enforced |
| POST | `/api/orders/{id}/cancel` | `id` UUID | `OrderResponse` | CUSTOMER, ADMIN, INTERNAL; only PENDING orders cancellable |

`OrderResponse`: `id`, `customerId`, `status`, `currencyCode`, `totalAmount`, `items`, `createdAt`, `updatedAt`.

`OrderItemResponse`: `id`, `productId`, `sku`, `productName`, `unitPrice`, `quantity`, `lineTotal`.

`customerId` must equal the JWT `uid`. The backend order persistence service currently hardcodes `currencyCode` to `INR`.

### Admin catalogue endpoints (not called by the customer storefront)

| Method | Path | Request / query | Response | Access |
|---|---|---|---|---|
| POST | `/api/products` | `ProductRequest`: `sku`, `name`, `description`, `price`, `categoryId` | `ProductResponse` | ADMIN |
| PUT | `/api/products/{id}` | `ProductUpdateRequest`: `name`, `description`, `price`, `categoryId`, `status` | `ProductResponse` | ADMIN |
| PATCH | `/api/products/{id}/status` | Query `value` = ProductStatus | `ProductResponse` | ADMIN |
| POST | `/api/products/{id}/archive` | None | `ProductResponse` | ADMIN |
| POST | `/api/categories` | `CategoryRequest`: `name`, `description`, `active` | `CategoryResponse` | ADMIN |
| PUT | `/api/categories/{id}` | `CategoryRequest`: `name`, `description`, `active` | `CategoryResponse` | ADMIN |

### Internal inventory and payment endpoints (not callable by customer role)

| Method | Path | Request / response | Access |
|---|---|---|---|
| POST | `/api/inventory/stock` | `{ productId, initialQuantity }` → `StockResponse` | ADMIN, INTERNAL |
| GET | `/api/inventory/stock/{productId}` | `StockResponse` | ADMIN, INTERNAL |
| POST | `/api/inventory/stock/{productId}/adjust` | `{ delta }` → `StockResponse` | ADMIN, INTERNAL |
| POST | `/api/inventory/reservations` | `{ productId, orderId, quantity, idempotencyKey, expiryMinutes }` → `ReservationResponse` | ADMIN, INTERNAL |
| GET | `/api/inventory/reservations/{id}` | `ReservationResponse` | ADMIN, INTERNAL |
| POST | `/api/inventory/reservations/{id}/commit` | `ReservationResponse` | ADMIN, INTERNAL |
| POST | `/api/inventory/reservations/{id}/release` | `ReservationResponse` | ADMIN, INTERNAL |
| GET | `/api/payments/orders/{orderId}` | `PaymentResponse` | ADMIN, INTERNAL |
| GET | `/api/payments/{paymentId}` | `PaymentResponse` | ADMIN, INTERNAL |

`StockResponse`: `productId`, `onHand`, `reserved`, `available`, `createdAt`, `updatedAt`.

`ReservationResponse`: `id`, `productId`, `orderId`, `quantity`, `idempotencyKey`, `status`, `expiresAt`, `createdAt`, `updatedAt`.

`PaymentResponse`: `id`, `orderId`, `customerId`, `amount`, `currencyCode`, `status`, `providerReference`, `failureReason`, `createdAt`, `updatedAt`.

### Missing customer APIs confirmed by source inspection

There is no customer cart API or cart merge endpoint, customer profile endpoint, address/shipping endpoint, customer stock endpoint, product image URL, product variant model, external payment initiation endpoint, provider callback or payment-signature verification endpoint. The frontend deliberately does not invent these.

## 3. Bug and mismatch log

| # | Frontend before correction | Backend/source expectation | Correction / disposition |
|---:|---|---|---|
| 1 | Product and cart amounts defaulted to USD. | `OrderPersistenceService` sets order currency to INR. | Display fallback changed to INR; README and contract notes updated. |
| 2 | Checkout polling used the initial order status and did not stop based on the fetched status. | Order status changes asynchronously through Kafka saga events. | Poll interval now reads current query data and stops on terminal states. |
| 3 | Terminal status list omitted `INVENTORY_REJECTED` and `COMPENSATION_REQUIRED`. | Both are real `OrderStatus` enum values and do not have customer-side next actions. | Both included in terminal status handling. |
| 4 | A 401 removed an unused `cf_user` key but left the Zustand-persisted user intact. | Expired JWT must invalidate the local session. | 401 now calls Zustand `logout`, clears token and persisted user, and redirects once for authenticated requests. |
| 5 | Login always navigated to `/checkout`. | Protected-route guard records the originally requested route in `next`. | Login now validates and honors the safe same-origin `next` path. |
| 6 | Logout did not remove cached order queries. | Order history is customer-specific. | Logout removes order, order-detail and checkout-status queries from TanStack Query cache. |
| 7 | Registration email did not enforce backend maximum length. | `RegisterRequest.email` max length is 254. | Zod schema now enforces email max 254 and password 12–72 on registration. |
| 8 | Empty `keyword` and `categoryId` query values could be sent. | Empty UUID query values should not be passed as a category UUID. | Axios helper omits empty optional query parameters. |
| 9 | Home page conflated empty catalogue and API failure. | API pages need distinct loading, empty and error states. | Home page now renders separate loading/error/empty states; category errors are visible. |
| 10 | Requested slide-over cart drawer and global shell search were absent. | These are frontend requirements, not backend endpoints. | Added a cart drawer, global search form and category navigation. |
| 11 | Several custom gray colors and orange brand/hero/product/error text drifted from the specified palette. | Orange reserved for purchase CTAs and active filter state; canvas/white/ink/muted palette specified. | Removed extra grays and non-CTA orange usage; scan reports zero banned rounded/shadow/blur/gradient classes. |
| 12 | Original backend archive had no gateway CORS configuration. | Direct cross-origin frontend requests require gateway CORS. | Combined release contains `globalcors` allowlist, `COMMERCEFLOW_CORS_ALLOWED_ORIGIN` in `.env.deploy.example`, and gateway environment pass-through in `docker-compose.deploy.yml`. |

## 4. Flow verification and limitations

1. Browse: public GET products/categories through gateway.
2. Search/filter/sort: URL query parameters map to `keyword`, `categoryId`, `status`, `page`, `size`, `sort`.
3. Guest cart: Zustand persists product snapshots in localStorage. The backend has no cart endpoint, so there is no server merge. Cart line count is capped at 50 to match `CreateOrderRequest.items` validation.
4. Login/register: exact DTO fields; bearer JWT stored in localStorage. Register success routes to login; login honors the requested `next` route.
5. Checkout: POST order uses `customerId` from login response and product `id`/quantity pairs. Backend validates `customerId` against JWT `uid`.
6. Inventory/payment: Kafka workflow runs server-side. Customer UI cannot call internal inventory/payment read endpoints.
7. Confirmation: frontend polls GET `/api/orders/{id}` and stops for `INVENTORY_REJECTED`, `CONFIRMED`, `PAYMENT_FAILED`, `FULFILLMENT_FAILED`, `COMPENSATION_REQUIRED`, or `CANCELLED`.

No card entry, shipping form, payment signature callback or stock counter is shown because the supplied backend does not support them for customers.

## 5. Corrected source files

The following complete replacement files are included in `frontend/`:

- `frontend/src/App.tsx`
- `frontend/src/api.ts`
- `frontend/src/store.ts`
- `frontend/src/types.ts`
- `frontend/src/index.css`
- `frontend/README.md`
- `frontend/API-CONTRACT.md`
- `frontend/.env.example`

The gateway CORS changes are included in:

- `api-gateway/src/main/resources/application.yml`
- `.env.deploy.example`
- `docker-compose.deploy.yml`

## 6. Verification evidence and outstanding work

- TypeScript/TSX source parsing: passed using the TypeScript compiler parser.
- `package.json` JSON parsing: passed.
- API Gateway YAML parsing: passed.
- Deployment Compose YAML parsing: passed.
- Brutalist banned-class scan: zero non-none rounded classes, zero non-none shadow classes, zero backdrop-blur classes, zero gradient classes.
- Frontend source scan: zero TODO/FIXME markers and zero explicit `any` types.
- `npm install`: timed out while contacting the package registry; no `node_modules` were available.
- Consequently `tsc -b`, `vite build`, browser interaction tests, CORS preflight against a running gateway, and live end-to-end order/payment-saga tests remain **not executed**.
