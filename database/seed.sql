
-- ============================================================
-- Multi-Threaded Banking Transaction Processing System
-- Synthetic Seed Data
-- ============================================================

BEGIN;

-- ============================================================
-- 1. INSERT SYNTHETIC CUSTOMERS
-- ============================================================

INSERT INTO customers (full_name, email)
VALUES
    ('Rahul Sharma', 'rahul.sharma@example.com'),
    ('Priya Patel', 'priya.patel@example.com'),
    ('Amit Verma', 'amit.verma@example.com'),
    ('Neha Singh', 'neha.singh@example.com');


-- ============================================================
-- 2. INSERT SYNTHETIC BANK ACCOUNTS
-- ============================================================

INSERT INTO accounts (
    account_number,
    customer_id,
    balance,
    status
)
VALUES
    (
        'ACC1001',
        (SELECT customer_id
         FROM customers
         WHERE email = 'rahul.sharma@example.com'),
        10000.00,
        'ACTIVE'
    ),
    (
        'ACC1002',
        (SELECT customer_id
         FROM customers
         WHERE email = 'rahul.sharma@example.com'),
        5000.00,
        'ACTIVE'
    ),
    (
        'ACC1003',
        (SELECT customer_id
         FROM customers
         WHERE email = 'priya.patel@example.com'),
        25000.00,
        'ACTIVE'
    ),
    (
        'ACC1004',
        (SELECT customer_id
         FROM customers
         WHERE email = 'amit.verma@example.com'),
        0.00,
        'ACTIVE'
    ),
    (
        'ACC1005',
        (SELECT customer_id
         FROM customers
         WHERE email = 'neha.singh@example.com'),
        15000.00,
        'INACTIVE'
    );


COMMIT;

-- ============================================================
-- End of seed data
-- ============================================================
