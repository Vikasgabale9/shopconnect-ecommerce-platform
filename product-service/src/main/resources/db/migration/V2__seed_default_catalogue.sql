INSERT INTO categories
    (id, name, slug, description, active, created_at, updated_at)
VALUES
    ('10000000-0000-0000-0000-000000000001',
     'Electronics', 'electronics',
     'Electronic devices and accessories', TRUE, NOW(), NOW()),

    ('10000000-0000-0000-0000-000000000002',
     'Clothing', 'clothing',
     'Fashion and everyday clothing', TRUE, NOW(), NOW()),

    ('10000000-0000-0000-0000-000000000003',
     'Home and Kitchen', 'home-kitchen',
     'Home essentials and kitchen products', TRUE, NOW(), NOW()),

    ('10000000-0000-0000-0000-000000000004',
     'Books', 'books',
     'Books and educational resources', TRUE, NOW(), NOW()),

    ('10000000-0000-0000-0000-000000000005',
     'Accessories', 'accessories',
     'Everyday personal and lifestyle accessories', TRUE, NOW(), NOW());

INSERT INTO products
    (id, sku, name, description, price, status, category_id, created_at, updated_at)
VALUES
    ('20000000-0000-0000-0000-000000000001',
     'ELEC-001', 'Wireless Bluetooth Headphones',
     'Wireless headphones with comfortable ear cushions',
     2499.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000001', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000002',
     'ELEC-002', 'USB-C Fast Charger',
     'Fast charging adapter for compatible devices',
     899.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000001', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000003',
     'ELEC-003', 'Wireless Mouse',
     'Ergonomic wireless mouse for work and everyday use',
     699.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000001', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000004',
     'CLTH-001', 'Classic Cotton T-Shirt',
     'Comfortable everyday cotton T-shirt',
     599.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000002', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000005',
     'CLTH-002', 'Casual Denim Jeans',
     'Regular-fit casual denim jeans',
     1499.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000002', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000006',
     'HOME-001', 'Stainless Steel Water Bottle',
     'Reusable stainless steel water bottle',
     499.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000003', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000007',
     'HOME-002', 'Ceramic Coffee Mug',
     'Ceramic mug for coffee and tea',
     299.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000003', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000008',
     'BOOK-001', 'Java Programming Guide',
     'An introductory guide to Java programming',
     799.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000004', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000009',
     'ACC-001', 'Everyday Backpack',
     'Multipurpose backpack for work and travel',
     1299.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000005', NOW(), NOW()),

    ('20000000-0000-0000-0000-000000000010',
     'ACC-002', 'Classic Wrist Watch',
     'Minimal everyday wrist watch',
     1899.00, 'ACTIVE',
     '10000000-0000-0000-0000-000000000005', NOW(), NOW());
