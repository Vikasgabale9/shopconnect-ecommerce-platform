# CommerceFlow frontend API contract

This contract was derived from the controllers and DTO records in the supplied backend archive. All routes below are called through the API Gateway on port `8080`; service ports must not be exposed to the browser.

## Authentication

- `POST /api/auth/register`
  - Request: `{ "email": string, "password": string }`
  - Validation: email required; password 12–72 characters.
  - Response `201`: `{ "message": "Registration successful" }`
- `POST /api/auth/login`
  - Request: `{ "email": string, "password": string }`
  - Response: `{ "accessToken": string, "tokenType": "Bearer", "expiresAt": ISO-8601, "userId": UUID, "role": string }`
  - JWT claims include `uid`, `roles`, `sub`, `iss`, `iat`, `exp`.
  - Frontend stores the access token in localStorage and sends `Authorization: Bearer <token>`. Token TTL defaults to 900 seconds.

## Catalogue

- `GET /api/products?status=ACTIVE&page=0&size=12&sort=createdAt,desc` (optional `keyword` and `categoryId` are omitted when blank)
  - Response: Spring Data `Page<ProductResponse>` with `content`, `totalElements`, `totalPages`, `number`, `size`, `first`, `last`, etc.
  - Product shape: `{ id, sku, name, description, price, status, categoryId, categoryName, createdAt, updatedAt }`.
- `GET /api/products/{id}` returns one `ProductResponse`.
- `GET /api/categories` returns `CategoryResponse[]`.
- `GET /api/categories/{id}` returns one category.
  - Category shape: `{ id, name, slug, description, active, createdAt, updatedAt }`.
- Admin catalogue operations exist: `POST /api/products`, `PUT /api/products/{id}`, `PATCH /api/products/{id}/status?value=...`, `POST /api/products/{id}/archive`, `POST /api/categories`, `PUT /api/categories/{id}`. They are not exposed as customer UI actions.

## Orders

- `POST /api/orders` requires CUSTOMER/ADMIN/INTERNAL role.
  - Request: `{ "customerId": UUID, "items": [{ "productId": UUID, "quantity": number }] }`.
  - `customerId` must equal the authenticated JWT `uid`.
  - Response: `{ id, customerId, status, currencyCode, totalAmount, items, createdAt, updatedAt }`.
  - Order item shape: `{ id, productId, sku, productName, unitPrice, quantity, lineTotal }`.
- `GET /api/orders?page=0&size=20&sort=createdAt,desc` returns a Spring Data page of orders for the authenticated customer.
- `GET /api/orders/{id}` returns the customer's order, or 404 if not owned by the caller.
- `POST /api/orders/{id}/cancel` cancels a cancellable order.
- Status enum: `PENDING`, `INVENTORY_RESERVED`, `INVENTORY_REJECTED`, `CONFIRMED`, `PAYMENT_FAILED`, `FULFILLMENT_FAILED`, `COMPENSATION_REQUIRED`, `CANCELLED`.

## Inventory and payment boundaries

Inventory endpoints exist (`POST /api/inventory/stock`, `GET /api/inventory/stock/{productId}`, adjustment and reservation endpoints), but gateway security restricts `/api/inventory/**` to ADMIN/INTERNAL. Customer UI must not call these endpoints to show stock.

Payment endpoints exist (`GET /api/payments/orders/{orderId}`, `GET /api/payments/{paymentId}`), but gateway security restricts `/api/payments/**` to ADMIN/INTERNAL. Payment is simulated by the backend event workflow. The frontend therefore polls the customer's order resource for the final saga status and does not claim to verify a provider signature.

## Missing backend capabilities

No customer cart API, cart merge endpoint, user profile endpoint, address/shipping endpoint, product image field, product variants, or external payment-provider initiation/verification endpoint was found. The frontend uses a localStorage guest cart, uses text-based product artwork instead of invented image URLs, and submits only the actual order DTO.


## Currency and browser integration notes

- `OrderPersistenceService` currently creates orders with `currencyCode` set to `INR`. The frontend therefore formats catalogue and cart amounts as INR. `ProductResponse` has no currency property, so if product currency changes in the backend, the product DTO or shared currency configuration must be updated as well.
- The original backend archive did not define API Gateway CORS rules. The combined frontend archive adds a precise `COMMERCEFLOW_CORS_ALLOWED_ORIGIN` allowlist to the gateway and passes the variable through `docker-compose.deploy.yml`. For local Vite development, `/api` is proxied to `http://localhost:8080`, so browser requests are same-origin.
