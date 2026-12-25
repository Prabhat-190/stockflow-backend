# Interview Preparation

## 60-second introduction
"StockFlow is an e-commerce order and inventory backend I built with Java 21 and Spring Boot. The core
problem I focused on is overselling: when many customers buy the same product simultaneously, stock must
never go negative. I solved it with PostgreSQL row-level locking inside a single transaction, a
reserved-stock lifecycle for pending orders, and idempotent order placement. It has JWT auth with
role-based access, Redis caching for the catalogue, transactional audit events, Docker Compose setup, and
46 automated tests — including a Testcontainers test where 50 concurrent buyers compete for 10 units and
exactly 10 succeed."

## 3-minute detailed explanation
Start with the problem: naive read-check-write oversells under concurrency. Then the flow: customer
orders → inventory rows locked with SELECT FOR UPDATE in product-id order (deadlock avoidance) → stock
checked and reserved (available→reserved) → order saved with server-side prices and price snapshots →
audit event written in the same transaction, notification after commit. Payment success consumes reserved stock; failure or
cancellation returns it; payment and cancellation lock the order row so exactly one wins; duplicate
payment/cancel are rejected by status checks plus DB unique constraints. Idempotency-Key makes order
retries safe. Around that core: BCrypt+JWT auth where public registration can only create customers,
Redis catalogue cache with TTL/invalidation (never trusted for stock decisions) plus rate limiting,
admin dashboard from aggregation queries, global exception handling with consistent error JSON, Swagger,
Postman collection, a small web UI, Docker multi-stage build, GitHub Actions CI. Testing: Mockito unit
tests for business rules, Testcontainers PostgreSQL integration tests for locking/rollback/races — because
locking is a database property mocks can't prove. Limitations I'd fix next: reservation expiry for
abandoned PENDING orders, real payment webhooks, Flyway migrations.

## Project-specific questions (41)

**Q1. What problem does StockFlow solve?**
E-commerce order/inventory backend where stock must never oversell under concurrency. Customers order+pay/cancel, admins manage catalogue/stock/dashboard.

**Q2. Walk me through order placement.**
Auth → validate DTO → merge duplicate lines → lock inventory rows in product-id order (SELECT FOR UPDATE) → check stock → reserve (available→reserved) → price from DB → save order+items + audit event in same tx → commit → notification. Any failure rolls back everything.

**Q3. How do you prevent overselling?**
Pessimistic row locking inside one transaction, plus CHECK(available_stock>=0) in DB. Second buyer waits on lock, re-reads 0, gets 409.

**Q4. Why pessimistic over optimistic locking?**
Contention on hot products is expected; optimistic would cause retry storms and user-visible failures. Short row lock serialises only that product. Optimistic suits low-contention updates.

**Q5. How do you avoid deadlocks in multi-product orders?**
Always lock inventory rows in ascending product-id order, so two orders can't hold rows in opposite order. Order row is locked before inventory in pay/cancel — one global lock order.

**Q6. What is reserved stock and why not deduct directly?**
PENDING order holds stock without owning it. Success consumes reserved; failure/cancel returns it to available. Direct deduction would lose the distinction and complicate restore logic.

**Q7. Why is available stock not reduced at payment?**
It was already reduced at reservation. Reducing again = double deduction, a classic bug my unit test explicitly asserts against.

**Q8. How do payment and cancellation not clash?**
Both lock the order row first (findByIdForUpdate). One commits, other then sees non-PENDING status and is rejected. Tested with simultaneous threads.

**Q9. How is duplicate payment prevented?**
Status check under order lock + payments.order_id UNIQUE constraint. Even a code bug can't insert a second payment.

**Q10. How is duplicate cancellation prevented from restoring stock twice?**
Status flips to CANCELLED in same transaction as restore, under order lock. Repeat cancel sees CANCELLED → 409, restores nothing.

**Q11. What is the Idempotency-Key for?**
Safe retries: same key+user returns original order instead of reserving twice. Backed by UNIQUE(user_id,idempotency_key).

**Q12. Why never trust client prices?**
Client can send price=1. Server reads price from DB and snapshots price_at_purchase on the item.

**Q13. Why price_at_purchase snapshot?**
Later price edits must not rewrite what a customer actually paid / refund amounts.

**Q14. How does auth work?**
BCrypt hash stored; login returns HMAC-signed JWT (24h, secret from env); filter verifies and sets ROLE_ authority; stateless.

**Q15. Can a user register as ADMIN?**
No. Register DTO has no role field; service hard-codes CUSTOMER. Admins are seeded/provisioned only.

**Q16. How are passwords protected?**
BCrypt with per-password salt, never returned in DTOs, never logged.

**Q17. What do you cache and what not?**
Product detail/list (TTL 10m, evicted on writes). Never stock for decisions — ordering reads PostgreSQL under lock.

**Q18. Cache key design?**
Includes name/category/price range/page/size/sort, so different queries don't collide.

**Q19. What if Redis goes down?**
Rate limiter fails open. Cache misses fall through to DB (Spring Cache Redis errors would surface on catalogue reads — acceptable trade-off; ordering path doesn't depend on Redis).

**Q20. How do events/audit work without describing rolled-back orders?**
Audit is written by an @EventListener inside the order transaction, so it rolls back with a failed order. Notifications use @TransactionalEventListener(AFTER_COMMIT). My first design wrote audit after commit in REQUIRES_NEW — the 50-buyer test deadlocked the Hikari pool because each order held one connection and waited for a second. Fixing that is a great debugging story.

**Q21. Why not Kafka?**
Single service, in-process events are enough. Kafka adds ops cost; needed only for cross-service/async-at-scale needs.

**Q22. Why modular monolith?**
One team/domain, ACID transactions across order+inventory are trivial. Split only when scaling/team boundaries demand it.

**Q23. Soft delete vs hard delete?**
Products are soft-deleted (active=false) so historical order_items keep valid FKs and history; catalogue queries filter active=true.

**Q24. How is the dashboard computed?**
Simple COUNT/SUM aggregation queries (customers, orders by status, confirmed revenue, low/out-of-stock). No fake numbers.

**Q25. Low-stock definition?**
available between 1 and 5; out-of-stock = 0. Simple, explainable thresholds.

**Q26. Error handling design?**
@RestControllerAdvice maps custom exceptions to status codes with consistent {timestamp,status,message,path} JSON.

**Q27. Which status code for insufficient stock and why?**
409 Conflict — request is valid but conflicts with current resource state. Not 400 (not malformed), not 500.

**Q28. Validation strategy?**
Bean Validation on DTOs (@NotBlank,@DecimalMin price>0,@Min quantity>=1) → 400 with field messages; service checks business rules.

**Q29. How do you test concurrency?**
Testcontainers real PostgreSQL, ExecutorService+CountDownLatch: stock=10, 50 buyers → assert exactly 10 success/40 rejected/available=0. H2 wouldn't prove Postgres locking.

**Q30. Why Testcontainers over mocks for this?**
Locking behaviour is a database property; mocks can't prove SELECT FOR UPDATE semantics.

**Q31. Transaction rollback test?**
Multi-product order where one item is out of stock → assert other product's stock unchanged and zero orders.

**Q32. What happens if order creation fails midway?**
@Transactional rollback: inventory updates, order, items all undone. No partial reservation leaks.

**Q33. Pagination/sorting?**
Pageable with page/size (capped 100) and sort field+direction; response carries totals.

**Q34. Search implementation?**
JPQL with nullable params: name substring case-insensitive, category exact, price range; only active products.

**Q35. N+1 concerns?**
Order items/products are LAZY; responses built inside transaction. Catalogue list does a stock lookup per product — known trade-off, fixable with a join projection if it becomes hot.

**Q36. Why BigDecimal for money?**
Exact decimal arithmetic; double causes 0.1+0.2 errors unacceptable in totals.

**Q37. How are secrets managed?**
Env vars (JWT_SECRET, DB creds, seed passwords), .env.example documents them, defaults marked dev-only, JWT secret length validated at startup.

**Q38. Docker setup?**
Multi-stage build (Maven+JDK21 → JRE-only runtime, non-root), compose with app+Postgres+Redis, healthchecks, named volume for DB persistence.

**Q39. CI pipeline?**
GitHub Actions: checkout, JDK21+ Maven cache, mvn test (incl. Testcontainers), package jar.

**Q40. Actuator usage?**
Only health/info exposed; health is public for load balancers, details require auth.

**Q41. Biggest limitation?**
PENDING orders hold reserved stock forever — production needs reservation expiry job. Also mock payments, no refresh-token revocation.

## Spring Boot questions (10)

**Q41. What is dependency injection and why constructor injection?**
Spring supplies collaborators; constructor injection makes dependencies explicit, final, and unit-testable without reflection.

**Q42. @Component vs @Service vs @Repository?**
All beans; stereotypes communicate layer intent, @Repository adds exception translation.

**Q43. How does Spring Boot auto-configuration work?**
Classpath + properties trigger conditional bean registration (e.g. DataSource, JPA) with sensible defaults you can override.

**Q44. @Transactional — how does it work?**
Proxy wraps method; begins tx, commits on success, rolls back on RuntimeException. Self-invocation bypasses proxy — a classic pitfall.

**Q45. Checked vs unchecked exception rollback?**
Default: rollback on RuntimeException/Error only; checked exceptions commit unless rollbackFor specified.

**Q46. JPA entity lifecycle states?**
Transient → managed (persist/merge) → detached → removed. Dirty checking flushes managed changes at commit.

**Q47. FetchType LAZY vs EAGER?**
LAZY loads on access (needs open tx), EAGER always joins/selects. Default LAZY for collections, EAGER for many-to-one — I set LAZY explicitly.

**Q48. Spring Security filter chain?**
Ordered filters: rate limit → JWT auth → authorization rules → controller. Stateless session policy for APIs.

**Q49. How does @Cacheable work?**
Proxy checks cache by key before invoking; @CacheEvict invalidates. Self-calls bypass it, same proxy caveat as @Transactional.

**Q50. Profiles in this project?**
default (env-driven), dev (seed data), test (simple cache, no rate limit, create-drop).

## Database & transaction questions (10)

**Q51. ACID explained with this project?**
Atomic order tx; Consistency via constraints; Isolation via row locks; Durability via Postgres WAL/volume.

**Q52. Isolation levels?**
READ COMMITTED (Postgres default) suffices because FOR UPDATE locks rows; REPEATABLE READ/SERIALIZABLE add aborts/retries.

**Q53. What does SELECT FOR UPDATE do?**
Locks selected rows until tx end; other txs wanting the lock wait (or NOWAIT/SKIP LOCKED variants).

**Q54. Index trade-offs?**
Faster reads on filtered columns, slower writes + storage. Indexed email, category, user_id, status, FK columns.

**Q55. Why unique constraints beyond app checks?**
App check-then-insert races; DB unique index is atomic and cannot be raced.

**Q56. Foreign keys — why enforce in DB?**
Referential integrity even if another app/script writes; prevents orphan order_items.

**Q57. Normalisation here?**
3NF: product data once, order_items reference it, price snapshot is intentional denormalisation for history.

**Q58. When would you denormalise?**
Read-heavy aggregates (e.g. cached dashboard counters) when query cost proves it, accepting staleness complexity.

**Q59. Connection pooling?**
HikariCP default in Spring Boot; pool size bounds DB concurrency — important under the 50-buyer test.

**Q60. ddl-auto update risks?**
Fine for dev; production needs versioned migrations (Flyway) — update never drops/renames safely.

## Redis questions (5)

**Q61. Cache hit vs miss?**
Hit: served from Redis. Miss: read DB, populate cache, return. Hit ratio drives benefit.

**Q62. TTL purpose?**
Bounds staleness and memory; 10 min for catalogue balances freshness vs DB load.

**Q63. Cache invalidation strategy?**
Evict product caches on create/update/delete/stock change (allEntries — simple and safe at this scale).

**Q64. Why not cache stock for ordering?**
Stale stock → oversell. Cache is for display; decisions need authoritative locked reads.

**Q65. Rate limiting with Redis?**
INCR per IP per minute window + EXPIRE; >120 → 429. Atomic INCR makes it race-safe across instances.

## Concurrency questions (5)

**Q66. Race condition definition?**
Outcome depends on thread interleaving — both buyers reading available=1 before either writes.

**Q67. Thread vs transaction?**
Threads are execution; transactions are DB atomicity units. Locking coordinates transactions across app instances too, unlike synchronized.

**Q68. Why not synchronized in Java?**
Only works in one JVM; breaks with multiple instances and doesn't roll back with DB tx.

**Q69. Deadlock example here?**
Order A locks product1 wants product2; order B opposite. Consistent lock ordering prevents it.

**Q70. CountDownLatch in tests?**
Releases all buyer threads simultaneously to maximise contention — without it threads start staggered and test proves little.

## System design questions (5)

**Q71. Scale to 10x traffic?**
Stateless app → horizontal replicas behind LB; Redis cache absorbs catalogue reads; DB indexes/pool tuning; hot-product lock contention remains the bottleneck by design (correctness first).

**Q72. Flash sale with 100k buyers for 100 units?**
Queue/admission control, reserve-with-expiry, maybe atomic decrement UPDATE ... WHERE available>=qty, CDN catalogue, rate limits. Pessimistic lock alone would queue too long.

**Q73. Add real payments?**
Gateway integration + webhook as source of truth, payment state machine, idempotent webhook handling, reconciliation job.

**Q74. Split into microservices?**
Only with team/scale pressure: catalogue, orders, payments, notifications — then sagas replace local transactions, much harder inventory consistency.

**Q75. Reservation expiry design?**
expires_at on PENDING orders + scheduled job (lock order, restore stock, mark EXPIRED/CANCELLED), idempotent and race-safe via same order lock.


## Design decisions & trade-offs (one-liners)
- Pessimistic locking: correctness under contention over raw throughput on hot products.
- Reserved-stock model: explicit lifecycle over direct deduction.
- Monolith: ACID simplicity over independent scaling (not needed yet).
- Cache catalogue only: speed where safe, authority where it matters.
- Audit in-tx + notification after commit: truth without pool deadlock.

## Common follow-ups to expect
- "Show me the locking code" → InventoryRepository.findAllByProductIdsForUpdate + OrderService.createOrder.
- "What if the app crashes mid-order?" → transaction rolls back; no partial reservation.
- "What if two app instances run?" → locks live in PostgreSQL, so it still works; Redis rate limit is shared too.
- "How do you know it works?" → run mvn test; the 50-buyer test asserts exact numbers.
- "What would you improve?" → reservation expiry, Flyway, refresh tokens, join projection for catalogue stock.
