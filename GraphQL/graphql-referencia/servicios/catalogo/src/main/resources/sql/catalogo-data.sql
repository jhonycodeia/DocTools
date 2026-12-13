INSERT INTO catalog_category (id, name, description, parent_id) VALUES
    ('c-home', 'Oficina en casa', 'Artículos para organizar el espacio de trabajo.', NULL);
INSERT INTO catalog_category (id, name, description, parent_id) VALUES
    ('c-accessories', 'Accesorios de escritorio', 'Objetos para complementar tu escritorio.', 'c-home'),
    ('c-furniture', 'Mobiliario', 'Muebles y soluciones de oficina.', 'c-home');
INSERT INTO catalog_category (id, name, description, parent_id) VALUES
    ('c-peripherals', 'Periféricos de escritorio', 'Teclados, ratones y accesorios de entrada.', 'c-accessories'),
    ('c-lighting', 'Iluminación de escritorio', 'Lámparas y accesorios de luz.', 'c-accessories');
INSERT INTO catalog_category (id, name, description, parent_id) VALUES
    ('c-mechanical', 'Teclados mecánicos', 'Teclados con interruptores individuales.', 'c-peripherals'),
    ('c-workstations', 'Estaciones de trabajo', 'Equipo para ampliar el puesto de trabajo.', 'c-furniture');

INSERT INTO catalog_brand (id, name, website) VALUES
    ('b-andes', 'Andes Escritorio', 'https://andes.example.com'),
    ('b-luz', 'Luz Serena', 'https://luz.example.com'),
    ('b-madera', 'Madera Norte', NULL);

INSERT INTO catalog_product (
    id, sku, name, description, price_amount, currency, weight_grams, warehouse_code,
    stock, status, version, created_at, tracking_id, category_id, brand_id
) VALUES
    ('p-keyboard', 'TEC-MEC-001', 'Teclado mecánico de escritorio', 'Teclado compacto para oficina.',
     189900.00, 'COP', 850, 'BOG-01', 24, 'ACTIVE', 0, '2025-01-05 14:00:00+00:00',
     '00000000-0000-4000-8000-000000000001', 'c-mechanical', 'b-andes'),
    ('p-mouse', 'RAT-ERG-001', 'Ratón ergonómico', 'Ratón óptico de baja latencia.',
     79900.00, 'COP', 110, 'BOG-01', 48, 'ACTIVE', 0, '2025-01-05 14:05:00+00:00',
     '00000000-0000-4000-8000-000000000002', 'c-peripherals', 'b-andes'),
    ('p-desk', 'ESC-AJU-001', 'Escritorio ajustable', NULL,
     459900.00, 'COP', 14500, 'BOG-01', 6, 'ACTIVE', 0, '2025-01-05 14:10:00+00:00',
     '00000000-0000-4000-8000-000000000003', 'c-workstations', 'b-madera'),
    ('p-lamp', 'LAM-LED-001', 'Lámpara de escritorio', 'Luz cálida con intensidad regulable.',
     129900.00, 'COP', 450, 'BOG-01', 15, 'ACTIVE', 0, '2025-01-05 14:15:00+00:00',
     '00000000-0000-4000-8000-000000000004', 'c-lighting', 'b-luz'),
    ('p-bundle', 'COM-ESC-001', 'Kit de escritorio', NULL,
     259900.00, 'COP', 1050, 'BOG-01', 8, 'ACTIVE', 0, '2025-01-05 14:20:00+00:00',
     '00000000-0000-4000-8000-000000000005', 'c-peripherals', 'b-andes'),
    ('p-prototype', 'PRO-TAP-001', 'Tapete de prototipo', NULL,
     15.00, 'USD', 120, 'BOG-02', 0, 'DRAFT', 0, '2025-01-05 14:25:00+00:00',
     '00000000-0000-4000-8000-000000000006', 'c-accessories', NULL);

INSERT INTO catalog_related_product (source_id, related_id, list_position) VALUES
    ('p-keyboard', 'p-mouse', 1),
    ('p-keyboard', 'p-bundle', 2),
    ('p-mouse', 'p-keyboard', 1),
    ('p-desk', 'p-lamp', 1),
    ('p-lamp', 'p-desk', 1),
    ('p-bundle', 'p-keyboard', 1),
    ('p-bundle', 'p-mouse', 2);
