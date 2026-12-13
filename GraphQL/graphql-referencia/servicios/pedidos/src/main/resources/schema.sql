-- Los importes se almacenan en unidades mínimas enteras de una sola moneda.
CREATE TABLE offer_snapshot (
    product_id VARCHAR(100) PRIMARY KEY,
    unit_price_cents INTEGER NOT NULL CHECK (unit_price_cents >= 0),
    warehouse_code VARCHAR(60) NOT NULL,
    available INTEGER NOT NULL CHECK (available >= 0)
);

CREATE TABLE purchase_order (
    id VARCHAR(100) PRIMARY KEY,
    customer VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL,
    version INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    total_cents BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL,
    recipient VARCHAR(120) NOT NULL,
    street VARCHAR(180) NOT NULL,
    city VARCHAR(120) NOT NULL,
    country VARCHAR(2) NOT NULL,
    instructions VARCHAR(250)
);

CREATE INDEX orders_by_customer_created ON purchase_order (customer, created_at, id);

CREATE TABLE purchase_line (
    order_id VARCHAR(100) NOT NULL REFERENCES purchase_order(id),
    product_id VARCHAR(100) NOT NULL,
    unit_price_cents INTEGER NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    warehouse_code VARCHAR(60) NOT NULL,
    PRIMARY KEY (order_id, product_id)
);

-- La reclamación se inserta antes del pedido en la misma transacción.
CREATE TABLE checkout_claim (
    customer VARCHAR(120) NOT NULL,
    idem_key VARCHAR(100) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    order_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (customer, idem_key)
);

-- Serializa el otorgamiento de secuencias hasta commit para evitar saltos en la repetición.
CREATE TABLE event_clock (
    control_id INTEGER PRIMARY KEY,
    last_sequence BIGINT NOT NULL
);

CREATE TABLE order_outbox (
    sequence BIGINT PRIMARY KEY,
    order_id VARCHAR(100) NOT NULL REFERENCES purchase_order(id),
    customer VARCHAR(120) NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    kind VARCHAR(20) NOT NULL,
    total_cents BIGINT NOT NULL,
    previous_status VARCHAR(20),
    next_status VARCHAR(20),
    order_version INTEGER NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX outbox_by_customer_sequence ON order_outbox (customer, sequence);
CREATE INDEX outbox_by_order_sequence ON order_outbox (order_id, sequence);
CREATE INDEX outbox_for_publication ON order_outbox (published_at, sequence);
