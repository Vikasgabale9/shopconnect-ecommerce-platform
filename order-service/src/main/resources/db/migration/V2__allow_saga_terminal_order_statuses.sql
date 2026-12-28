ALTER TABLE customer_orders
    DROP CONSTRAINT IF EXISTS chk_customer_order_status;

ALTER TABLE customer_orders
    ADD CONSTRAINT chk_customer_order_status
    CHECK (status IN (
        'PENDING',
        'INVENTORY_RESERVED',
        'INVENTORY_REJECTED',
        'CONFIRMED',
        'PAYMENT_FAILED',
        'CANCELLED',
        'FULFILLMENT_FAILED',
        'COMPENSATION_REQUIRED'
    ));
