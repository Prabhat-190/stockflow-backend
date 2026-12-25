# Architecture

Modular monolith, classic Controller → Service → Repository layering. One deployable, clear boundaries.

```
com.stockflow
├── config/      Security, cache, OpenAPI, dev data seeder
├── controller/  REST endpoints only: parse request, call service, return DTO
├── service/     ALL business logic + transaction boundaries
├── repository/  Spring Data JPA interfaces (+ locking queries)
├── entity/      JPA entities + enums
├── dto/         Request/response records (entities never leave the API)
├── exception/   Custom exceptions + @RestControllerAdvice global handler
├── security/    JWT service/filter, Redis rate-limit filter
├── event/       Order events + listener (audit in-tx, notification after commit)
└── util/        CurrentUser helper
```

## Request flow
1. `RateLimitFilter` (Redis, per IP, fail-open) → 2. `JwtAuthenticationFilter` validates the Bearer token
and loads the user → 3. Spring Security authorization rules (public / CUSTOMER / ADMIN) →
4. Controller validates DTO (`@Valid`) → 5. Service runs business logic inside `@Transactional` →
6. Repository/JPA → PostgreSQL. Exceptions bubble to `GlobalExceptionHandler` → consistent JSON error.

## Key decisions & trade-offs
- **Monolith over microservices**: one team, one database, transactions stay simple. Modules could be split later along service boundaries.
- **Pessimistic locking over optimistic**: stock contention is exactly where retries hurt; a short row lock is simpler to reason about and test. Cost: buyers of the same product serialise briefly.
- **Reserved stock model**: order → reserve, payment success → consume, failure/cancel → release. Mirrors real commerce and makes every state transition auditable.
- **Audit in same transaction, notification after commit**: audit rolls back with a failed order; users are only notified about committed orders. (An earlier REQUIRES_NEW-after-commit audit design deadlocked the connection pool under the 50-buyer test — it needed a second connection while the first was still held. The test caught it; this design is the fix.)
- **Cache only the catalogue**: reads scale via Redis; writes/decisions always hit PostgreSQL.
- **DTO records**: no entity leakage (password hashes can never be serialized), validation at the edge.
- **Constructor injection everywhere**, no field injection, no unnecessary interfaces (services are concrete classes).

## Authentication workflow
Register (BCrypt hash stored, role forced to CUSTOMER) / login (BCrypt match) → JWT signed with
HMAC-SHA (secret from `JWT_SECRET` env, ≥32 chars, 24h expiry) → client sends `Authorization: Bearer …`
→ filter verifies signature+expiry, loads user, sets `ROLE_ADMIN`/`ROLE_CUSTOMER` authority → stateless,
no server session.
