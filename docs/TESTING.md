# Testing

Run everything: `mvn test` (integration tests need Docker for Testcontainers, or set
`TEST_DB_URL/TEST_DB_USERNAME/TEST_DB_PASSWORD` to use an existing PostgreSQL).

## Unit tests (JUnit 5 + Mockito) — fast, no Spring context
- AuthServiceTest: registration forces CUSTOMER + BCrypt, duplicate email, login success/failure.
- ProductServiceTest: create also creates inventory, soft delete, missing/deleted product 404s, update.
- OrderServiceTest: reserve stock + server-side pricing, insufficient stock leaves stock untouched,
  unknown product, idempotent replay, ownership rules (customer vs admin), cancel restores stock,
  duplicate cancel and cancel-after-confirm rejected.
- PaymentServiceTest: success consumes reserved (available not double-deducted), failure restores,
  duplicate payment / pay-cancelled / pay-someone-else's-order rejected.
- InventoryAndAdminTest: replenish, negative-stock guard, dashboard aggregation.
- JwtServiceTest: token round-trip, tampered token, short secret rejected.

## Integration tests (real PostgreSQL via Testcontainers)
- **stock=1, 2 concurrent buyers → exactly 1 success, 1 out-of-stock, final available=0.**
- **stock=10, 50 concurrent buyers (ExecutorService + CountDownLatch) → exactly 10 successes, 40 rejected, available=0, reserved=10, 10 orders.**
- Multi-product order with one item out of stock → whole transaction rolls back, other product untouched.
- Multi-product success → correct server total and per-product stock.
- Simultaneous payment + cancellation → exactly one wins, stock consistent with the winner.
- Audit log written with the order transaction.
- MockMvc API tests: register→order→pay happy path, 401 unauthenticated, 403 customer hitting admin
  endpoints, dashboard, validation 400, duplicate email 409, out-of-stock 409.

## What is NOT claimed
No coverage percentage or performance benchmark is advertised. The concurrency numbers above are
assertions in the test suite — run `mvn test` and read the result yourself.
