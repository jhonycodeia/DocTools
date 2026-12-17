-- Esquema exclusivamente didáctico de la base rabbitmq_lab.
CREATE TABLE IF NOT EXISTS lab_orders (
    event_id UUID PRIMARY KEY,
    order_id TEXT NOT NULL,
    description TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS lab_outbox (
    event_id UUID PRIMARY KEY REFERENCES lab_orders(event_id),
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS lab_outbox_pending ON lab_outbox (created_at, event_id)
    WHERE published_at IS NULL;

CREATE TABLE IF NOT EXISTS lab_inbox (
    event_id UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS lab_order_projection (
    event_id UUID PRIMARY KEY REFERENCES lab_inbox(event_id),
    order_id TEXT NOT NULL
);
