# Project Explanation (simple English + Hinglish)

## What is StockFlow?
An e-commerce backend. Customers see products, place orders, pay (mock), and cancel. Admins manage
products, stock, and see sales numbers. The special part: **stock can never be oversold**, even if
50 people click "buy" in the same second.
*Hinglish: Ye ek online dukaan ka backend hai. Sabse khaas baat — stock kabhi zyada nahi bik sakta,
chahe 50 log ek saath order karein.*

## The stock story (most important)
Every product has two numbers: `availableStock` (can be sold) and `reservedStock` (kept aside for a
pending order).
- Order placed → available −qty, reserved +qty. *(Samaan side mein rakh diya.)*
- Payment success → reserved −qty. Available does not change again. *(Samaan customer ka ho gaya.)*
- Payment fail / cancel → reserved −qty, available +qty. *(Samaan wapas shelf par.)*

## Race condition, simply
Last 1 piece. Two customers order at the same time. If both just *read* "available = 1" and then order,
both succeed — oversold! This is a race condition.
*Hinglish: Dono ne ek saath dekha "1 piece bacha hai", dono ne order kar diya — gadbad.*
Fix: lock the inventory row in PostgreSQL (`SELECT ... FOR UPDATE`) before checking. Second customer
waits, then sees available = 0 and gets "out of stock". Lock → check → reserve, inside one transaction.
*Hinglish: Pehle taala (lock), phir check, phir reserve. Isliye ek hi jeetega.*

## ACID in this project
- **Atomicity**: order + items + stock change all succeed or all roll back. Half an order is impossible.
- **Consistency**: DB constraints (stock ≥ 0, one payment per order) always hold.
- **Isolation**: row locks make concurrent orders behave as if they ran one by one for that product.
- **Durability**: committed orders survive a server restart (PostgreSQL on disk/volume).

## JWT auth, simply
Login gives a signed token (like a stamped entry pass). Every request shows the pass; server verifies
the stamp and expiry without storing sessions. Passwords are stored only as BCrypt hashes.
*Hinglish: Token matlab mohar laga pass — server bina session rakhe pehchan leta hai.*

## Redis cache, simply
Product list is read far more than it changes, so it is kept in Redis for 10 minutes (TTL).
Cache hit = answer from Redis, fast. Cache miss = read PostgreSQL, then store in Redis.
When a product changes, cache is cleared (invalidation) so nobody sees old data for long.
But ordering never trusts the cache — stock is always checked in PostgreSQL under lock.
*Hinglish: Catalogue ki photocopy Redis mein rakhi hai speed ke liye, par order hamesha asli register
(PostgreSQL) dekh kar hota hai.*

## Events & audit
An event fires inside the order transaction; a listener writes the audit log in that same transaction,
so a rolled-back order takes its audit entry with it. The user notification fires only after commit.
*Hinglish: Diary (audit) entry order ke saath hi likhti hai — order fail toh entry bhi gayab. Notification commit ke baad jaati hai.*

## Idempotency
If the network retries "place order", the same `Idempotency-Key` returns the original order instead of
creating a second one. *Hinglish: Ek hi request do baar aa jaye toh order ek hi banta hai.*

## How to demo in 2 minutes
1. `docker compose up --build`, open http://localhost:8080, login as customer1.
2. Order the "Limited Edition Sneakers" (stock 1) — succeeds. Order again — 409 out of stock.
3. Pay with mock success → CONFIRMED. Login as admin → dashboard shows revenue.
4. Run `mvn test` and show the 50-buyer concurrency test passing.
