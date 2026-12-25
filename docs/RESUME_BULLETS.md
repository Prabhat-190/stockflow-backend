# Resume bullets (only verified functionality)

**StockFlow – Order & Inventory Management System** | Java 21, Spring Boot 3, PostgreSQL, Redis, Docker
- Built a concurrency-safe e-commerce backend (JWT auth, role-based access, product/inventory/order/payment APIs) where PostgreSQL pessimistic row locking (`SELECT ... FOR UPDATE`, consistent lock ordering) guarantees no overselling — verified by an integration test with 50 concurrent buyers competing for 10 units (exactly 10 succeed).
- Designed a reserved-stock lifecycle (reserve on order, consume on payment success, restore on failure/cancellation) with idempotent order placement via `Idempotency-Key`, duplicate-payment/cancellation protection, and a transactional audit trail via Spring events.
- Implemented Redis catalogue caching (TTL + invalidation, stock decisions always from PostgreSQL), per-IP rate limiting, admin dashboard aggregations, Swagger/OpenAPI, a Postman collection, and a lightweight web UI.
- Wrote 46 automated tests (JUnit 5/Mockito unit tests + Testcontainers PostgreSQL integration tests for concurrency, rollback, and payment-vs-cancellation races); Docker Compose setup (app + PostgreSQL + Redis) and GitHub Actions CI.

Tip: keep 3 bullets if space is tight — merge bullets 3 and 4. Do not add metrics you cannot explain.
