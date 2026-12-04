-- ============================================================
-- Migration 002: Frozen accounts, customer KYC status, UPI channel
-- ============================================================
--
-- Purpose (ADR-027):
--   - accounts.status may be FROZEN: debits are refused, credits
--     are accepted (a debit freeze).
--   - customers.kyc_status is VERIFIED or PENDING: a customer with
--     pending KYC cannot debit an account; credits are accepted.
--   - UPI is a supported channel (UPI payments are transfers).
--
-- For databases created before this migration. New databases get
-- the same definitions from schema.sql.
--
-- Run as postgres (the table owner) in each database:
--   banking_db, banking_test_db, banking_benchmark_db
--
-- Safe to run more than once. Existing rows keep their values:
-- every existing customer becomes VERIFIED, and no account changes
-- status. All statements run in one transaction.
-- ============================================================

BEGIN;

-- 1. Account status: add FROZEN.
ALTER TABLE accounts
    DROP CONSTRAINT IF EXISTS chk_accounts_status;

ALTER TABLE accounts
    ADD CONSTRAINT chk_accounts_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'FROZEN'));

-- 2. Customer KYC status.
ALTER TABLE customers
    ADD COLUMN IF NOT EXISTS kyc_status VARCHAR(20) NOT NULL
        DEFAULT 'VERIFIED';

ALTER TABLE customers
    DROP CONSTRAINT IF EXISTS chk_customers_kyc_status;

ALTER TABLE customers
    ADD CONSTRAINT chk_customers_kyc_status
        CHECK (kyc_status IN ('VERIFIED', 'PENDING'));

-- 3. Channel UPI for successful transactions. Same definition as
--    schema.sql, with UPI added to the channel list.
ALTER TABLE transactions
    DROP CONSTRAINT IF EXISTS chk_successful_transaction;

ALTER TABLE transactions
    ADD CONSTRAINT chk_successful_transaction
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
        );

COMMIT;
