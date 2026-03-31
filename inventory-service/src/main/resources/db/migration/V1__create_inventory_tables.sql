CREATE TABLE IF NOT EXISTS inventory_items (
    id BIGSERIAL PRIMARY KEY,
    sku VARCHAR(60) NOT NULL UNIQUE,
    available_quantity INTEGER NOT NULL,
    version BIGINT
);

INSERT INTO inventory_items (sku, available_quantity, version)
VALUES ('BOOK-ARCH-001', 100, 0)
ON CONFLICT (sku) DO NOTHING;
