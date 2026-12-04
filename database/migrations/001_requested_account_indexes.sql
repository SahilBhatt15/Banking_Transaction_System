-- ============================================================
-- Migration 001: Partial indexes for requested account numbers
-- ============================================================
--
-- Purpose:
--   Report 5 (customer history) finds FAILED and REJECTED rows by
--   requested account number, because their account IDs are NULL
--   (ADR-019). Without an index, each lookup is a seq scan of the
--   transactions table (PERFORMANCE_ANALYSIS.md, section 9.3).
--
-- For databases created before this migration. New databases get
-- the same indexes from schema.sql.
--
-- Run as postgres (the table owner) in each database:
--   banking_db, banking_test_db, banking_benchmark_db
--
-- Safe to run more than once (IF NOT EXISTS). No data is changed.
-- ============================================================

BEGIN;

CREATE INDEX IF NOT EXISTS idx_transactions_requested_source
    ON transactions(requested_source_account)
    WHERE source_account_id IS NULL;

CREATE INDEX IF NOT EXISTS idx_transactions_requested_destination
    ON transactions(requested_destination_account)
    WHERE destination_account_id IS NULL;

COMMIT;

-- Refresh planner statistics for the table.
ANALYZE transactions;
