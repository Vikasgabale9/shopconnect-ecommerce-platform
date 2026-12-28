CREATE TABLE stock_items (
    product_id UUID PRIMARY KEY,
    on_hand INTEGER NOT NULL CHECK (on_hand >= 0),
    reserved INTEGER NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_stock_reserved_not_above_on_hand CHECK (reserved <= on_hand)
);

CREATE TABLE stock_reservations (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES stock_items(product_id),
    order_id UUID,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    idempotency_key VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_reservation_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT chk_reservation_status CHECK (status IN ('RESERVED', 'COMMITTED', 'RELEASED', 'EXPIRED'))
);

CREATE INDEX idx_reservation_status_expiry ON stock_reservations(status, expires_at);
CREATE INDEX idx_reservation_product ON stock_reservations(product_id);
