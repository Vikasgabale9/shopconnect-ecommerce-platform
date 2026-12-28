CREATE TABLE customer_orders (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    status VARCHAR(24) NOT NULL,
    currency_code VARCHAR(3) NOT NULL,
    total_amount NUMERIC(14,2) NOT NULL CHECK (total_amount >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_customer_order_status CHECK (status IN ('PENDING', 'INVENTORY_RESERVED', 'INVENTORY_REJECTED', 'CONFIRMED', 'PAYMENT_FAILED', 'CANCELLED'))
);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    product_sku_snapshot VARCHAR(64) NOT NULL,
    product_name_snapshot VARCHAR(160) NOT NULL,
    unit_price_snapshot NUMERIC(12,2) NOT NULL CHECK (unit_price_snapshot > 0),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    line_total NUMERIC(14,2) NOT NULL CHECK (line_total > 0)
);

CREATE INDEX idx_customer_orders_status ON customer_orders(status);
CREATE INDEX idx_customer_orders_created_at ON customer_orders(created_at);
CREATE INDEX idx_order_items_product ON order_items(product_id);
