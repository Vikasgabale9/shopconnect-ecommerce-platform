# Phase 3 — Service Discovery and API Gateway

Eureka is the service registry. Business services and the gateway register as Eureka clients. The gateway routes requests to service IDs through load-balanced discovery.

Initial routes:
- `/api/products/**` → Product Service
- `/api/categories/**` → Product Service
- `/api/orders/**` → Order Service
- `/api/inventory/**` → Inventory Service
- `/api/payments/**` → Payment Service

The gateway is reactive. Do not add servlet MVC dependencies to the gateway module. Discovery locator is disabled to avoid unintentionally exposing every registered service.
