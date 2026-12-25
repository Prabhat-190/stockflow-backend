# StockFlow – Order & Inventory Management System

A production-style e-commerce backend built with **Java 21 + Spring Boot 3**, focused on the hardest
real problem in commerce backends: **never overselling stock under concurrency**.

Customers browse products, place orders that *reserve* stock atomically, simulate payment, and cancel
pending orders. Admins manage products/inventory and see a dashboard. PostgreSQL row-level locking
(`SELECT ... FOR UPDATE`) guarantees that with stock = 10 and 50 simultaneous buyers, exactly 10 orders
succeed and 40 get a clean out-of-stock response — proven by an automated integration test against real
PostgreSQL, not by claim.

## Why this project (design highlights)

- **Concurrency-safe inventory** — pessimistic locking, consistent lock ordering for multi-product orders (deadlock avoidance), DB check constraints as a second line of defence.
- **Idempotent order placement** — optional `Idempotency-Key` header; a retried request returns the original order instead of reserving stock twice.
- **Stock lifecycle** — `available → reserved → consumed` (payment success) or `reserved → available` (payment failure / cancellation). Available stock is never deducted twice.
- **Payment vs cancellation race** — both lock the order row first; exactly one wins.
- **Audit trail** — Spring events write `audit_logs` in the same transaction as the order (rolled-back order = rolled-back audit), notifications fire after commit.
- **Security** — BCrypt passwords, stateless JWT, role-based authorization; public registration can only create CUSTOMER accounts.
- **Redis** — product catalogue caching with TTL + invalidation, and per-IP API rate limiting (fails open if Redis is down).
- **Tested** — 46 automated tests: Mockito unit tests + Testcontainers PostgreSQL integration tests including the 50-buyer concurrency scenario.

## Tech stack

Java 21 · Spring Boot 3.4 · Spring Web · Spring Data JPA/Hibernate · Spring Security + JWT (JJWT) ·
PostgreSQL 16 · Redis 7 · Spring Cache · Spring Events · Actuator · Bean Validation · Lombok ·
Swagger/OpenAPI (springdoc) · JUnit 5 · Mockito · Testcontainers · Docker · Docker Compose · GitHub Actions · SLF4J

Deliberately **not** used: Kafka, Kubernetes, microservices, real payment gateways — a modular monolith
is the right size for this problem, and every line is explainable in an interview.

## Architecture

```mermaid
flowchart LR
  Client[Web UI / Postman] -->|REST + JWT| API[Spring Boot API]
  API --> Sec[Security filter chain<br/>rate limit + JWT]
  Sec --> C[Controllers] --> S[Services<br/>business logic + transactions]
  S --> R[Spring Data JPA] --> PG[(PostgreSQL<br/>source of truth)]
  S -->|cache catalogue| Redis[(Redis<br/>cache + rate limit)]
  S -->|order events| E[Event listeners<br/>audit in-tx + notification after commit]
  E --> PG
```

```mermaid
sequenceDiagram
  participant C as Customer
  participant API as OrderService (@Transactional)
  participant DB as PostgreSQL
  C->>API: POST /api/orders {items}
  API->>DB: SELECT inventory ... FOR UPDATE (product-id order)
  Note over DB: concurrent buyers queue on the row lock
  API->>API: check stock, price from DB, reserve stock
  API->>DB: INSERT order + order_items, UPDATE inventory
  API-->>C: 201 PENDING order
  Note over API,DB: any failure rolls back everything, stock included
```

## Database

```mermaid
erDiagram
  users ||--o{ orders : places
  orders ||--|{ order_items : contains
  products ||--o{ order_items : "ordered in"
  products ||--|| inventory : has
  orders ||--o| payments : "paid by"
  orders ||--o{ audit_logs : "audited in"
```

Tables: `users, products, inventory, orders, order_items, payments, audit_logs` — with foreign keys,
unique constraints (email, one payment per order, one inventory row per product, idempotency key per user),
check constraints (`stock >= 0`, `quantity > 0`, `price > 0`) and indexes on email/category/user/status.
Full schema: `src/main/resources/schema.sql`, details in [docs/DATABASE.md](docs/DATABASE.md).

## Run it

### Docker (recommended, macOS / Windows / Linux)
```bash
git clone <your-repo-url> && cd stockflow-backend
docker compose up --build
```
- Web UI: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

Demo accounts (seeded in Docker/dev only — change via `.env`, see `.env.example`):
`admin@stockflow.dev / Admin@123` · `customer1@stockflow.dev / Customer@123` (customer1–5), 30 products seeded.

### Local without Docker
Needs JDK 21, Maven, PostgreSQL and Redis running, then:
```bash
export DB_URL=jdbc:postgresql://localhost:5432/stockflow DB_USERNAME=stockflow DB_PASSWORD=stockflow
export JWT_SECRET=change-me-to-a-long-random-secret-at-least-32-chars SEED_ENABLED=true
mvn spring-boot:run
```

## API summary

| Method | Endpoint | Who | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register (always CUSTOMER) |
| POST | `/api/auth/login` | public | Login → JWT |
| GET | `/api/products?name=&category=&minPrice=&maxPrice=&page=&size=&sort=price,asc` | public | Search/filter/paginate (cached) |
| GET | `/api/products/{id}` | public | Product detail (cached) |
| POST/PUT/DELETE | `/api/products[/{id}]` | ADMIN | Create/update/soft-delete |
| GET | `/api/inventory/{productId}` | logged in | Stock check |
| PATCH | `/api/inventory/{productId}/stock` | ADMIN | Add/remove stock |
| POST | `/api/orders` | CUSTOMER | Place order (reserves stock; `Idempotency-Key` supported) |
| GET | `/api/orders/{id}` · `/api/orders/my-orders` | owner/ADMIN | View orders |
| POST | `/api/orders/{id}/cancel` | owner/ADMIN | Cancel PENDING order, restore stock |
| POST | `/api/payments` | owner | Mock payment `{orderId, simulateSuccess}` |
| GET | `/api/payments/{orderId}` | owner/ADMIN | Payment detail |
| GET | `/api/admin/orders` · `/api/admin/dashboard` | ADMIN | All orders / statistics |
| GET | `/actuator/health` | public | Health check |

Status codes: 200 OK · 201 Created · 400 validation · 401 unauthenticated · 403 forbidden ·
404 not found · 409 conflict/insufficient stock · 429 rate limited · 500 server error.
Errors always look like `{"timestamp": "...", "status": 409, "message": "...", "path": "/api/orders"}`.
Full examples: [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md). Postman collection: `postman/StockFlow.postman_collection.json`
(login auto-saves the JWT into the `{{token}}` collection variable).

### Quick taste
```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"customer1@stockflow.dev","password":"Customer@123"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')
curl -s "localhost:8080/api/products?category=Electronics&size=3"
curl -s -X POST localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: my-first-order' -d '{"items":[{"productId":1,"quantity":2}]}'
```

## How concurrency safety works (the interview answer)

Two customers buy the last unit at the same instant. Without protection both read `available=1`, both
pass the check, both order → oversold. StockFlow instead runs order placement in one transaction and
locks the inventory rows with `SELECT ... FOR UPDATE` (JPA `@Lock(PESSIMISTIC_WRITE)`). The second
transaction waits at the lock; when it proceeds it re-reads stock = 0 and fails with
`InsufficientStockException` → HTTP 409. Multi-product orders lock rows in ascending product-id order so
two orders can never deadlock by grabbing rows in opposite orders. Check constraints
(`available_stock >= 0`) make negative stock impossible even if application code had a bug.
*Hinglish: pehle lock, phir check, phir reserve — isliye do log ek hi last piece nahi le sakte.*

## Redis caching

Product detail/list responses are cached (`@Cacheable`, 10-minute TTL, cache key includes search +
pagination + sort parameters) and evicted on any product/inventory change (`@CacheEvict`).
**Stock used for ordering is never cached** — order placement always reads PostgreSQL under lock, so a
stale cache can show a slightly old catalogue but can never cause an oversell. Redis also backs a
per-IP fixed-window rate limiter (120 req/min, HTTP 429) that fails open if Redis is unavailable.

## Testing

```bash
mvn test
```
46 tests: unit tests (Mockito) for auth, products, orders, payments, inventory, dashboard, JWT; and
integration tests against real PostgreSQL via Testcontainers (Docker required; or point
`TEST_DB_URL/TEST_DB_USERNAME/TEST_DB_PASSWORD` at an existing PostgreSQL) covering:
stock=1 with 2 buyers, **stock=10 with 50 buyers → exactly 10 succeed**, multi-product rollback,
simultaneous payment vs cancellation, audit-trail, and full MockMvc API flows with auth rules.
CI runs the same suite on every push (`.github/workflows/ci.yml`). See [docs/TESTING.md](docs/TESTING.md).

## Documentation

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — layers, request flow, events, trade-offs
- [docs/DATABASE.md](docs/DATABASE.md) — tables, constraints, indexes, locking
- [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md) — every endpoint with examples
- [docs/TESTING.md](docs/TESTING.md) — test strategy and how to run
- [docs/INTERVIEW_PREPARATION.md](docs/INTERVIEW_PREPARATION.md) — 76 Q75 Q&AA, 60-second & 3-minute pitches
- [docs/PROJECT_EXPLANATION.md](docs/PROJECT_EXPLANATION.md) — simple-English + Hinglish walkthrough

## Known limitations & future work

- Mock payments only (by design); a real gateway would add webhooks + payment-state reconciliation.
- PENDING orders hold reserved stock indefinitely; production would add a reservation expiry job.
- Single-instance rate limiting via Redis is fine; JWTs are not revocable before expiry (add a denylist if needed).
- Schema via Hibernate `ddl-auto=update` in dev; production should use Flyway/Liquibase migrations.
- Future: refresh tokens, order status history endpoint, email notifications, optimistic-locking comparison, read replica for catalogue.

## Deployment note (Railway)

Create a Railway project with PostgreSQL + Redis plugins, deploy this repo (Dockerfile is detected),
and set `DB_URL` (JDBC form), `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `JWT_SECRET`,
`SEED_ENABLED=false`. The app binds to `$PORT` automatically.
