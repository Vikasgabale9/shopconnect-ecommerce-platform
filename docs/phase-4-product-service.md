# Phase 4 — Product Service

## Responsibility
Owns product catalogue and category data. It does not own stock quantity.

## Product fields
UUID identifier, SKU, name, description, price, status, category, created/updated timestamps.

## Category fields
UUID identifier, name, slug, description, active flag, created/updated timestamps.

## API surface
- `POST /api/products`
- `GET /api/products/{id}`
- `GET /api/products`
- `PUT /api/products/{id}`
- `PATCH /api/products/{id}/status`
- `POST /api/products/{id}/archive`
- `POST /api/categories`
- `GET /api/categories`
- `GET /api/categories/{id}`
- `PUT /api/categories/{id}`

List endpoint supports pagination and optional keyword, category, and status filters. Product creation validates SKU uniqueness, positive price, and category existence.

## Notes
The current implementation is a first usable catalogue slice. More advanced sorting allowlists, optimistic locking, audit history, and comprehensive integration tests can be strengthened in the dedicated testing/reliability phases.
