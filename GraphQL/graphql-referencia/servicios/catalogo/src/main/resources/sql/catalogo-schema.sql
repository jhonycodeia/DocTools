-- Árbol de categorías y relación opcional de marca.
CREATE TABLE catalog_category (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    parent_id VARCHAR(64) REFERENCES catalog_category(id),
    CHECK (parent_id <> id)
);

CREATE TABLE catalog_brand (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    website VARCHAR(500)
);

-- Las restricciones también protegen contra carreras que no se detecten durante la validación previa.
CREATE TABLE catalog_product (
    id VARCHAR(64) PRIMARY KEY,
    sku VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    price_amount NUMERIC(19, 4) NOT NULL CHECK (price_amount >= 0),
    currency VARCHAR(3) NOT NULL CHECK (currency IN ('COP', 'USD', 'EUR')),
    weight_grams INTEGER NOT NULL CHECK (weight_grams > 0),
    warehouse_code VARCHAR(24) NOT NULL,
    stock INTEGER NOT NULL CHECK (stock >= 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    version BIGINT NOT NULL CHECK (version >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    tracking_id UUID NOT NULL UNIQUE,
    category_id VARCHAR(64) NOT NULL REFERENCES catalog_category(id),
    brand_id VARCHAR(64) REFERENCES catalog_brand(id)
);

CREATE TABLE catalog_related_product (
    source_id VARCHAR(64) NOT NULL REFERENCES catalog_product(id),
    related_id VARCHAR(64) NOT NULL REFERENCES catalog_product(id),
    list_position INTEGER NOT NULL CHECK (list_position > 0),
    PRIMARY KEY (source_id, related_id),
    UNIQUE (source_id, list_position),
    CHECK (source_id <> related_id)
);

CREATE INDEX ix_catalog_category_parent ON catalog_category(parent_id, id);
CREATE INDEX ix_catalog_product_category ON catalog_product(category_id, id);
CREATE INDEX ix_catalog_product_brand ON catalog_product(brand_id, id);
CREATE INDEX ix_catalog_product_price ON catalog_product(price_amount, id);
CREATE INDEX ix_catalog_product_name ON catalog_product(name, id);
