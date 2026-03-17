CREATE TABLE reservations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id VARCHAR(255) NOT NULL,
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_reservations_order ON reservations(order_id);
CREATE UNIQUE INDEX idx_reservations_order_product ON reservations(order_id, product_id);
