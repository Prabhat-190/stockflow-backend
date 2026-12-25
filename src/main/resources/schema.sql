-- Reference schema. Hibernate creates this automatically in dev (ddl-auto=update).
-- Use this file to create the schema manually in a fresh PostgreSQL database.
CREATE TABLE users (id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, email VARCHAR(255) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL, role VARCHAR(20) NOT NULL, created_at TIMESTAMP NOT NULL);
CREATE TABLE products (id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, description VARCHAR(1000),
  category VARCHAR(255) NOT NULL, price NUMERIC(12,2) NOT NULL CHECK (price > 0), active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL);
CREATE INDEX idx_products_category ON products(category);
CREATE TABLE inventory (id BIGSERIAL PRIMARY KEY, product_id BIGINT NOT NULL UNIQUE REFERENCES products(id),
  available_stock INT NOT NULL CHECK (available_stock >= 0), reserved_stock INT NOT NULL CHECK (reserved_stock >= 0),
  updated_at TIMESTAMP NOT NULL);
CREATE TABLE orders (id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
  total_amount NUMERIC(14,2) NOT NULL, order_status VARCHAR(30) NOT NULL, idempotency_key VARCHAR(255),
  created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL,
  CONSTRAINT uq_orders_user_idempotency UNIQUE (user_id, idempotency_key));
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE TABLE order_items (id BIGSERIAL PRIMARY KEY, order_id BIGINT NOT NULL REFERENCES orders(id),
  product_id BIGINT NOT NULL REFERENCES products(id), quantity INT NOT NULL CHECK (quantity > 0),
  price_at_purchase NUMERIC(12,2) NOT NULL, subtotal NUMERIC(14,2) NOT NULL);
CREATE TABLE payments (id BIGSERIAL PRIMARY KEY, order_id BIGINT NOT NULL UNIQUE REFERENCES orders(id),
  amount NUMERIC(14,2) NOT NULL, payment_status VARCHAR(20) NOT NULL,
  transaction_reference VARCHAR(255) NOT NULL UNIQUE, created_at TIMESTAMP NOT NULL);
CREATE TABLE audit_logs (id BIGSERIAL PRIMARY KEY, order_id BIGINT, action VARCHAR(255) NOT NULL,
  details VARCHAR(1000), created_at TIMESTAMP NOT NULL);
