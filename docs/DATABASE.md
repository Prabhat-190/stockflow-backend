# Database

PostgreSQL is the **source of truth** for stock. Redis never decides whether an order can be placed.

## Tables
| Table | Purpose | Key constraints |
|---|---|---|
| users | accounts | `email UNIQUE`, role ADMIN/CUSTOMER |
| products | catalogue | `price > 0`, soft delete via `active` |
| inventory | stock per product | `product_id UNIQUE` (1-to-1), `available_stock >= 0`, `reserved_stock >= 0` |
| orders | order header | FK user, `UNIQUE(user_id, idempotency_key)` |
| order_items | order lines | FKs, `quantity > 0`, `price_at_purchase` snapshot |
| payments | mock payments | `order_id UNIQUE` (one payment per order), `transaction_reference UNIQUE` |
| audit_logs | audit trail (same tx as order) | indexed by order_id |

Indexes: users(email), products(category, name), orders(user_id, order_status), order_items(order_id),
payments(order_id), audit_logs(order_id). Timestamps `created_at/updated_at` on mutable tables.

## Why these constraints matter
Application checks can have bugs or race; database constraints cannot be raced. Even if two transactions
somehow both tried to decrement the last unit, `CHECK (available_stock >= 0)` rejects the second.
`payments.order_id UNIQUE` makes double-payment impossible at the storage layer, not just in code.
`price_at_purchase` freezes the price the customer actually paid, so later price edits don't rewrite history.

## Locking
`InventoryRepository.findAllByProductIdsForUpdate` and `OrderRepository.findByIdForUpdate` use
`@Lock(PESSIMISTIC_WRITE)` → `SELECT ... FOR UPDATE`. Locks are held until transaction commit/rollback.
Inventory rows are always locked in ascending product-id order (deadlock avoidance); the order row is
locked before its inventory rows in payment/cancellation (consistent global order).

## Schema management
Dev/Docker: Hibernate `ddl-auto=update` creates/updates tables. `src/main/resources/schema.sql` documents
the equivalent DDL for manual setup. Production recommendation: Flyway migrations + `ddl-auto=validate`.

## Seed data (dev only)
1 admin + 5 customers + 30 products across Electronics/Accessories/Clothing/Books/Fitness/Home/Games,
including low-stock (3), last-unit (1) and out-of-stock (0) items for demoing edge cases.
Controlled by `SEED_ENABLED` and `SEED_*` env vars; never enable with default passwords in production.
