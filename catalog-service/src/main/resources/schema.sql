CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    price DECIMAL(12,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO products (sku, name, description, price, active)
SELECT 'BOOK-ARCH-001', 'Distributed Systems for Interviews', 'Reference item seeded for demo', 499.00, TRUE
WHERE NOT EXISTS (SELECT 1 FROM products WHERE sku = 'BOOK-ARCH-001');
