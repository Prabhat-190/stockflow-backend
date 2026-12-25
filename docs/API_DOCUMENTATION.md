# API Documentation

Base URL: `http://localhost:8080`. Interactive docs: `/swagger-ui.html` (click **Authorize**, paste JWT).
Authenticated calls need header `Authorization: Bearer <token>`.
Error format (all endpoints): `{"timestamp":"2026-12-22T22:00:00","status":409,"message":"...","path":"/api/orders"}`

## Auth
### POST /api/auth/register — public, 201
Request: `{"name":"Prabhat","email":"prabhat@example.com","password":"Customer@123"}`
Response: `{"token":"eyJ...","tokenType":"Bearer","userId":2,"name":"Prabhat","email":"prabhat@example.com","role":"CUSTOMER"}`
Errors: 400 validation · 409 duplicate email. Role is always CUSTOMER; there is no role field to abuse.

### POST /api/auth/login — public, 200
Request: `{"email":"customer1@stockflow.dev","password":"Customer@123"}` → same shape as register.
Error: 401 invalid credentials (same message for unknown email and wrong password).

## Products
### GET /api/products — public, 200 (cached)
Query: `name` (substring, case-insensitive), `category`, `minPrice`, `maxPrice`, `page` (0-based),
`size` (max 100), `sort=price,asc|desc` (any product field).
Response: `{"content":[{"id":1,"name":"Wireless Mouse","description":"...","category":"Electronics","price":899.00,"active":true,"availableStock":120,"createdAt":"...","updatedAt":"..."}],"page":0,"size":10,"totalElements":30,"totalPages":3}`

### GET /api/products/{id} — public, 200 (cached) · 404 if missing/soft-deleted

### POST /api/products — ADMIN, 201
`{"name":"Webcam","description":"1080p","category":"Electronics","price":2999,"initialStock":25}`
Creates product + inventory row together. Errors: 400 (blank name, price ≤ 0, negative stock) · 403 non-admin.

### PUT /api/products/{id} — ADMIN, 200 — same body (initialStock ignored). 404 unknown id.
### DELETE /api/products/{id} — ADMIN, 204 — soft delete; old orders keep working, product leaves catalogue.

## Inventory
### GET /api/inventory/{productId} — logged in, 200
`{"productId":1,"availableStock":118,"reservedStock":2}` · 404 unknown product.
### PATCH /api/inventory/{productId}/stock — ADMIN, 200
`{"quantityToAdd":50}` replenishes; negative values correct stock but never below zero (400 if it would).

## Orders
### POST /api/orders — CUSTOMER, 201
`{"items":[{"productId":1,"quantity":2},{"productId":3,"quantity":1}]}` — prices are read from DB,
never trusted from the client. Optional header `Idempotency-Key: <unique-string>` makes retries safe:
replaying the same key returns the original order.
Response: `{"id":10,"userId":2,"totalAmount":3797.00,"orderStatus":"PENDING","items":[{"productId":1,"productName":"Wireless Mouse","quantity":2,"priceAtPurchase":899.00,"subtotal":1798.00}],"createdAt":"..."}`
Errors: 400 invalid quantity/empty items · 401 · 404 unknown product · 409 insufficient stock.

### GET /api/orders/{id} — owner or ADMIN, 200 · 403 someone else's order · 404 unknown
### GET /api/orders/my-orders?page=&size= — 200, newest first, paged like products
### POST /api/orders/{id}/cancel — owner or ADMIN, 200
Only PENDING orders; restores reserved stock exactly once. 409 if already CONFIRMED/CANCELLED/PAYMENT_FAILED.

## Payments (mock)
### POST /api/payments — owner, 201
`{"orderId":10,"simulateSuccess":true}` → order CONFIRMED, reserved stock consumed.
`simulateSuccess:false` → order PAYMENT_FAILED, stock restored.
Response: `{"id":5,"orderId":10,"amount":3797.00,"paymentStatus":"SUCCESS","transactionReference":"TXN-...","createdAt":"..."}`
Errors: 403 not your order · 404 · 409 order not PENDING (includes duplicate payment attempts).

### GET /api/payments/{orderId} — owner or ADMIN, 200 · 404 if no payment yet

## Admin
### GET /api/admin/orders?page=&size= — ADMIN, 200, all orders newest first
### GET /api/admin/dashboard — ADMIN, 200
`{"totalCustomers":5,"totalProducts":30,"totalOrders":12,"confirmedOrders":7,"pendingOrders":2,"cancelledOrders":2,"failedPayments":1,"totalConfirmedRevenue":24500.00,"lowStockProducts":2,"outOfStockProducts":1}`
Low stock = 1–5 available. Revenue counts CONFIRMED orders only.

## Monitoring
### GET /actuator/health — public, 200 `{"status":"UP"}`

## Rate limiting
120 requests/minute per IP on `/api/**` (Redis). Beyond that: 429 `{"status":429,"message":"Too many requests, please retry later"}`.
