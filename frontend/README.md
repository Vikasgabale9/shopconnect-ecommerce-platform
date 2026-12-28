# CommerceFlow React Storefront

A React + TypeScript + Tailwind CSS storefront for the supplied CommerceFlow Spring Boot microservices backend.

## Stack

- React 19 + Vite + strict TypeScript
- Tailwind CSS v4
- React Router
- TanStack Query
- Zustand with localStorage persistence
- Axios
- React Hook Form + Zod

## Run locally

1. Start the CommerceFlow backend stack and confirm the API Gateway is available at `http://localhost:8080`.
2. Copy `.env.example` to `.env`.
3. Run:

```bash
npm install
npm run dev
```

Vite proxies `/api` to `http://localhost:8080`, so browser development does not require permissive backend CORS settings. Open the Vite URL shown in the terminal (normally `http://localhost:5173`).

For a different gateway address, set `VITE_API_BASE_URL=https://your-api-host/api` and configure `COMMERCEFLOW_CORS_ALLOWED_ORIGIN` in the API Gateway deployment to the exact frontend origin. Do not use wildcard origins with credentials. The current frontend uses bearer tokens and does not use cookies. The deployment compose file passes this CORS setting to the gateway.

## Production build

```bash
npm run build
npm run preview
```

Deploy `dist/` behind the same public origin as the gateway using a reverse proxy that routes `/api/**` to the API Gateway. Alternatively configure a precise allowed origin in the gateway's CORS configuration before using a separate frontend domain.

## Implemented flows

- Public product catalogue, category filter, keyword search, sorting and Spring Data pagination.
- Product detail and quantity selection.
- Global search, category navigation and a slide-over cart drawer.
- Guest cart persisted locally with Zustand (maximum 50 distinct order lines, matching the order DTO validation).
- Customer registration and login with JWT bearer authentication.
- Authenticated order creation using the exact `CreateOrderRequest` DTO.
- Order history, receipt view, cancellation of pending orders.
- Checkout polls the customer-authorized order endpoint for saga completion and stops on every terminal order status.

## Explicit backend limitations reflected in UI

- No cart endpoint: cart is browser-local and is not merged/synced to an account.
- No profile or shipping-address endpoint: checkout does not collect/store an address.
- No product image URL or variants in `ProductResponse`: product tiles use typographic SKU artwork; no fake product images or variant selectors.
- Inventory endpoints are ADMIN/INTERNAL-only: customer pages do not call them.
- Payment is a simulated Kafka-driven backend workflow. Payment GET endpoints are ADMIN/INTERNAL-only; customer checkout polls order status instead. No card fields or fake signature verification are presented.
- The order service creates orders with currency code `INR` in `OrderPersistenceService`. Product cards use INR to match that backend behavior; `ProductResponse` itself does not carry a currency field.

## Security notes

The backend JWT access token defaults to a 900-second TTL. The frontend stores it in localStorage to match the stateless bearer-token API. This is compatible with the supplied backend but exposes tokens to same-origin script execution; use a strict Content Security Policy, avoid untrusted scripts, and consider a backend-for-frontend with HttpOnly cookies for a hardened production deployment.

The supplied backend gateway security rules are authoritative. Do not expose internal service ports directly to the browser.
