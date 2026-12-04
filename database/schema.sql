
-- ============================================================
-- Multi-Threaded Banking Transaction Processing System
-- Database Schema
-- Database: PostgreSQL
-- ============================================================

BEGIN;

-- ============================================================
-- 1. CUSTOMERS TABLE
-- ============================================================

CREATE TABLE customers (
    customer_id BIGINT GENERATED ALWAYS AS IDENTITY,

    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    -- PENDING: the customer cannot debit an account (ADR-027)
    kyc_status VARCHAR(20) NOT NULL DEFAULT 'VERIFIED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_customers
        PRIMARY KEY (customer_id),

    CONSTRAINT uq_customers_email
        UNIQUE (email),

    CONSTRAINT chk_customer_name
        CHECK (LENGTH(TRIM(full_name)) > 0),

    CONSTRAINT chk_customers_kyc_status
        CHECK (kyc_status IN ('VERIFIED', 'PENDING'))
);


-- ============================================================
-- 2. ACCOUNTS TABLE
-- ============================================================

CREATE TABLE accounts (
    account_id BIGINT GENERATED ALWAYS AS IDENTITY,

    account_number VARCHAR(30) NOT NULL,
    customer_id BIGINT NOT NULL,
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_accounts
        PRIMARY KEY (account_id),

    CONSTRAINT uq_accounts_number
        UNIQUE (account_number),

    CONSTRAINT fk_accounts_customer
        FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id),

    CONSTRAINT chk_accounts_balance
        CHECK (
            balance >= 0
            AND balance <> 'NaN'::NUMERIC
        ),

    -- FROZEN: debits refused, credits accepted (ADR-027)
    CONSTRAINT chk_accounts_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'FROZEN'))
);


-- ============================================================
-- 3. TRANSACTIONS TABLE
-- ============================================================

CREATE TABLE transactions (
    id BIGINT GENERATED ALWAYS AS IDENTITY,

    transaction_id VARCHAR(100),
    transaction_type VARCHAR(20),

    source_account_id BIGINT,
    destination_account_id BIGINT,

    requested_source_account VARCHAR(100),
    requested_destination_account VARCHAR(100),

    requested_amount TEXT,
    amount NUMERIC(19, 2),

    channel VARCHAR(30),
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,

    CONSTRAINT pk_transactions
        PRIMARY KEY (id),

    CONSTRAINT uq_transaction_id
        UNIQUE (transaction_id),

    CONSTRAINT fk_transaction_source
        FOREIGN KEY (source_account_id)
        REFERENCES accounts(account_id),

    CONSTRAINT fk_transaction_destination
        FOREIGN KEY (destination_account_id)
        REFERENCES accounts(account_id),

    CONSTRAINT chk_transaction_id
        CHECK (
            transaction_id IS NULL
            OR LENGTH(TRIM(transaction_id)) > 0
        ),

    CONSTRAINT chk_transaction_amount
        CHECK (
            amount IS NULL
            OR (
                amount > 0
                AND amount <> 'NaN'::NUMERIC
            )
        ),

    CONSTRAINT chk_transaction_status
        CHECK (
            status IN (
                'PROCESSING',
                'SUCCESS',
                'FAILED',
                'REJECTED'
            )
        ),

    CONSTRAINT chk_transaction_completion
        CHECK (
            (status = 'PROCESSING' AND processed_at IS NULL)
            OR
            (status <> 'PROCESSING' AND processed_at IS NOT NULL)
        ),

    CONSTRAINT chk_successful_transaction
        CHECK (
            status <> 'SUCCESS'
            OR (
                transaction_id IS NOT NULL
                AND transaction_type IS NOT NULL
                AND transaction_type IN (
                    'DEPOSIT',
                    'WITHDRAWAL',
                    'TRANSFER'
                )
                AND amount IS NOT NULL
                AND amount > 0
                AND channel IS NOT NULL
                AND channel IN (
                    'ATM',
                    'INTERNET_BANKING',
                    'MOBILE_BANKING',
                    'BRANCH',
                    'UPI'
                )
                AND (
                    (
                        transaction_type = 'DEPOSIT'
                        AND source_account_id IS NULL
                        AND destination_account_id IS NOT NULL
                    )
                    OR
                    (
                        transaction_type = 'WITHDRAWAL'
                        AND source_account_id IS NOT NULL
                        AND destination_account_id IS NULL
                    )
                    OR
                    (
                        transaction_type = 'TRANSFER'
                        AND source_account_id IS NOT NULL
                        AND destination_account_id IS NOT NULL
                        AND source_account_id <> destination_account_id
                    )
                )
            )
        )
);


-- ============================================================
-- 4. TRANSACTION AUDIT TABLE
-- ============================================================

CREATE TABLE transaction_audit (
    audit_id BIGINT GENERATED ALWAYS AS IDENTITY,

    transaction_id BIGINT NOT NULL,

    event_type VARCHAR(50) NOT NULL,
    thread_name VARCHAR(100) NOT NULL,
    result VARCHAR(20) NOT NULL,
    duration_ms BIGINT NOT NULL DEFAULT 0,
    message TEXT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_transaction_audit
        PRIMARY KEY (audit_id),

    CONSTRAINT fk_audit_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES transactions(id),

    CONSTRAINT chk_audit_duration
        CHECK (duration_ms >= 0)
);


-- ============================================================
-- 5. FAILED TRANSACTIONS TABLE
-- ============================================================

CREATE TABLE failed_transactions (
    failure_id BIGINT GENERATED ALWAYS AS IDENTITY,

    transaction_id BIGINT NOT NULL,

    error_category VARCHAR(50) NOT NULL,
    failure_reason TEXT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_failed_transactions
        PRIMARY KEY (failure_id),

    CONSTRAINT fk_failure_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES transactions(id)
);


-- ============================================================
-- 6. DATABASE INDEXES
-- ============================================================

CREATE INDEX idx_accounts_customer_id
    ON accounts(customer_id);

CREATE INDEX idx_transactions_source_account
    ON transactions(source_account_id);

CREATE INDEX idx_transactions_destination_account
    ON transactions(destination_account_id);

CREATE INDEX idx_transactions_created_at
    ON transactions(created_at);

CREATE INDEX idx_transactions_status
    ON transactions(status);

CREATE INDEX idx_audit_transaction_id
    ON transaction_audit(transaction_id);

CREATE INDEX idx_failed_transaction_id
    ON failed_transactions(transaction_id);

CREATE INDEX idx_failed_error_category
    ON failed_transactions(error_category);

-- FAILED and REJECTED rows have NULL account IDs (ADR-019), so the
-- customer history report finds them by requested account number.
-- Partial: only rows without a linked account are indexed.
-- Added by database/migrations/001_requested_account_indexes.sql.
CREATE INDEX idx_transactions_requested_source
    ON transactions(requested_source_account)
    WHERE source_account_id IS NULL;

CREATE INDEX idx_transactions_requested_destination
    ON transactions(requested_destination_account)
    WHERE destination_account_id IS NULL;


COMMIT;

-- ============================================================
-- End of schema
-- ============================================================
