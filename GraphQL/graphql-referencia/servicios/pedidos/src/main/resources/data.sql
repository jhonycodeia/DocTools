-- Instantáneas locales de oferta. En un despliegue distribuido se sincronizan por eventos.
INSERT INTO offer_snapshot (product_id, unit_price_cents, warehouse_code, available) VALUES
    ('p-keyboard', 18990000, 'BOG-01', 99),
    ('p-mouse', 7990000, 'BOG-01', 99),
    ('p-desk', 45990000, 'BOG-01', 20),
    ('p-lamp', 12990000, 'BOG-01', 50),
    ('p-bundle', 25990000, 'BOG-01', 30);

INSERT INTO purchase_order
    (id, customer, status, version, created_at, total_cents, currency, recipient, street, city, country)
VALUES ('o-demo', 'cliente', 'PLACED', 0, TIMESTAMP WITH TIME ZONE '2026-01-10 15:00:00+00:00',
        26980000, 'COP', 'Cliente de ejemplo', 'Calle 10', 'Bogotá', 'CO');

INSERT INTO purchase_line (order_id, product_id, unit_price_cents, quantity, warehouse_code) VALUES
    ('o-demo', 'p-keyboard', 18990000, 1, 'BOG-01'),
    ('o-demo', 'p-mouse', 7990000, 1, 'BOG-01');

INSERT INTO event_clock (control_id, last_sequence) VALUES (1, 1);

INSERT INTO order_outbox
    (sequence, order_id, customer, occurred_at, kind, total_cents, order_version)
VALUES (1, 'o-demo', 'cliente', TIMESTAMP WITH TIME ZONE '2026-01-10 15:00:00+00:00',
        'PLACED', 26980000, 0);
