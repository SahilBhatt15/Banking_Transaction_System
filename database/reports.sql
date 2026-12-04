-- ============================================================
-- Multi-Threaded Banking Transaction Processing System
-- Analytical Reports (SQL-06 to SQL-10, and admin Report 6)
-- Database: PostgreSQL
-- ============================================================
--
-- Read-only. Run with psql, for example:
--
--   psql -h localhost -U banking_benchmark_user -d banking_benchmark_db
--        -v customer_id=1 -v min_transactions=100
--        -f database/reports.sql
--
-- Variables (defaults are set below when not given with -v):
--   min_transactions  Report 4 threshold, strictly "more than N".
--   customer_id       Report 5 customer.
--   from_date         Report 3 first day (YYYY-MM-DD), inclusive.
--                     Empty means 30 days before today.
--   to_date           Report 3 last day (YYYY-MM-DD), inclusive.
--                     Empty means today.
--   explain_prefix    Empty to run the reports. Set it to
--                     "EXPLAIN (ANALYZE, BUFFERS)" to print the
--                     execution plans of the same queries instead.
--
-- Optional filters (empty means no filter), added for the admin
-- reports in the UI (ADR-025):
--   filter_type       DEPOSIT, WITHDRAWAL or TRANSFER (Reports 1-5).
--   filter_customer   Customer ID: only accounts of this customer
--                     (Reports 1-4; Report 5 uses customer_id).
--   filter_account    Account number: only this account
--                     (Reports 1-5).
--   Reports 1 and 4 filter the ranked accounts. Reports 2 and 3
--   filter transactions by their requested account numbers, which
--   are stored for every SUCCESS and FAILED row. In Report 5 the
--   account filter narrows the customer's accounts, so DEBIT and
--   CREDIT are relative to that account.
--
-- Definitions:
--   Transaction volume (Reports 1 and 4) counts SUCCESS transactions
--   in which the account is the source or the destination. A transfer
--   counts once for each of its two accounts.
--
--   Account IDs on a transaction are written only when the financial
--   work commits (ADR-019). FAILED and REJECTED rows keep only the
--   requested account numbers, so Report 5 matches those rows by
--   account number.
--
--   Days (Report 3) follow the session TimeZone setting.
--
-- Each query sits between "-- @report <name>" and "-- @end" markers.
-- ReportQueriesIntegrationTest runs these exact blocks against
-- controlled data.
-- ============================================================

\if :{?min_transactions}
\else
\set min_transactions 100
\endif

\if :{?customer_id}
\else
\set customer_id 1
\endif

\if :{?from_date}
\else
\set from_date ''
\endif

\if :{?to_date}
\else
\set to_date ''
\endif

\if :{?explain_prefix}
\else
\set explain_prefix ''
\endif

\if :{?filter_type}
\else
\set filter_type ''
\endif

\if :{?filter_customer}
\else
\set filter_customer ''
\endif

\if :{?filter_account}
\else
\set filter_account ''
\endif


-- ============================================================
-- Report 1 (SQL-06): Top 10 accounts by transaction volume
-- Ranked by successful transaction count, then total amount.
-- ============================================================

\echo
\echo '=== Report 1: Top 10 accounts by transaction volume ==='

-- @report top_accounts_by_volume
:explain_prefix
WITH account_legs AS (
    SELECT t.source_account_id AS account_id, t.amount
    FROM transactions t
    WHERE t.status = 'SUCCESS'
      AND t.source_account_id IS NOT NULL
      AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
    UNION ALL
    SELECT t.destination_account_id AS account_id, t.amount
    FROM transactions t
    WHERE t.status = 'SUCCESS'
      AND t.destination_account_id IS NOT NULL
      AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
),
account_volume AS (
    SELECT l.account_id,
           COUNT(*) AS transaction_count,
           SUM(l.amount) AS total_amount
    FROM account_legs l
    GROUP BY l.account_id
)
SELECT a.account_number,
       c.full_name AS customer_name,
       a.status AS account_status,
       v.transaction_count,
       v.total_amount
FROM account_volume v
JOIN accounts a ON a.account_id = v.account_id
JOIN customers c ON c.customer_id = a.customer_id
WHERE (:'filter_customer' = ''
       OR a.customer_id = CAST(NULLIF(:'filter_customer', '') AS bigint))
  AND (:'filter_account' = '' OR a.account_number = :'filter_account')
ORDER BY v.transaction_count DESC,
         v.total_amount DESC,
         a.account_number
LIMIT 10;
-- @end


-- ============================================================
-- Report 2 (SQL-07): Failed transactions grouped by reason
-- Covers FAILED and REJECTED outcomes (both write a
-- failed_transactions row, ADR-018).
-- ============================================================

\echo
\echo '=== Report 2: Failed transactions grouped by reason ==='

-- @report failures_by_reason
:explain_prefix
SELECT f.error_category,
       t.status AS transaction_status,
       COUNT(*) AS failure_count,
       ROUND(100.0 * COUNT(*) / SUM(COUNT(*)) OVER (), 2)
           AS percent_of_failures,
       COALESCE(SUM(t.amount), 0) AS total_amount_attempted,
       MIN(f.created_at) AS first_seen,
       MAX(f.created_at) AS last_seen
FROM failed_transactions f
JOIN transactions t ON t.id = f.transaction_id
WHERE (:'filter_type' = '' OR t.transaction_type = :'filter_type')
  AND (:'filter_account' = ''
       OR :'filter_account' IN (t.requested_source_account,
                                t.requested_destination_account))
  AND (:'filter_customer' = ''
       OR EXISTS (
           SELECT 1
           FROM accounts fa
           WHERE fa.customer_id
                     = CAST(NULLIF(:'filter_customer', '') AS bigint)
             AND fa.account_number IN (t.requested_source_account,
                                       t.requested_destination_account)))
GROUP BY f.error_category, t.status
ORDER BY failure_count DESC,
         f.error_category,
         t.status;
-- @end


-- ============================================================
-- Report 3 (SQL-08): Daily transaction amount by transaction type
-- SUCCESS transactions only, within the date range.
-- ============================================================

\echo
\echo '=== Report 3: Daily transaction amount by transaction type ==='

-- @report daily_amount_by_type
:explain_prefix
SELECT CAST(t.created_at AS date) AS transaction_date,
       t.transaction_type,
       COUNT(*) AS transaction_count,
       SUM(t.amount) AS total_amount
FROM transactions t
WHERE t.status = 'SUCCESS'
  AND t.created_at >= COALESCE(
          CAST(NULLIF(:'from_date', '') AS date),
          CURRENT_DATE - 30)
  AND t.created_at < COALESCE(
          CAST(NULLIF(:'to_date', '') AS date),
          CURRENT_DATE) + 1
  AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
  AND (:'filter_account' = ''
       OR :'filter_account' IN (t.requested_source_account,
                                t.requested_destination_account))
  AND (:'filter_customer' = ''
       OR EXISTS (
           SELECT 1
           FROM accounts fa
           WHERE fa.customer_id
                     = CAST(NULLIF(:'filter_customer', '') AS bigint)
             AND fa.account_number IN (t.requested_source_account,
                                       t.requested_destination_account)))
GROUP BY CAST(t.created_at AS date),
         t.transaction_type
ORDER BY transaction_date,
         t.transaction_type;
-- @end


-- ============================================================
-- Report 4 (SQL-09): Accounts with more than N transactions
-- N = min_transactions; successful transactions, as in Report 1.
-- ============================================================

\echo
\echo '=== Report 4: Accounts with more than N transactions ==='

-- @report accounts_above_threshold
:explain_prefix
WITH account_legs AS (
    SELECT t.source_account_id AS account_id,
           t.amount,
           'DEBIT' AS direction
    FROM transactions t
    WHERE t.status = 'SUCCESS'
      AND t.source_account_id IS NOT NULL
      AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
    UNION ALL
    SELECT t.destination_account_id AS account_id,
           t.amount,
           'CREDIT' AS direction
    FROM transactions t
    WHERE t.status = 'SUCCESS'
      AND t.destination_account_id IS NOT NULL
      AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
)
SELECT a.account_number,
       a.status AS account_status,
       COUNT(*) AS transaction_count,
       COUNT(*) FILTER (WHERE l.direction = 'DEBIT') AS debit_count,
       COUNT(*) FILTER (WHERE l.direction = 'CREDIT') AS credit_count,
       SUM(l.amount) AS total_amount
FROM account_legs l
JOIN accounts a ON a.account_id = l.account_id
WHERE (:'filter_customer' = ''
       OR a.customer_id = CAST(NULLIF(:'filter_customer', '') AS bigint))
  AND (:'filter_account' = '' OR a.account_number = :'filter_account')
GROUP BY a.account_id, a.account_number, a.status
HAVING COUNT(*) > :min_transactions
ORDER BY transaction_count DESC,
         a.account_number;
-- @end


-- ============================================================
-- Report 5 (SQL-10): Complete transaction history for a customer
-- Every SUCCESS, FAILED and REJECTED transaction that involves any
-- account of the customer, oldest first. Direction is relative to
-- the customer: DEBIT (money out), CREDIT (money in) or INTERNAL
-- (between two of the customer's own accounts).
-- ============================================================

\echo
\echo '=== Report 5: Complete transaction history for a customer ==='

-- @report customer_history
:explain_prefix
WITH customer_accounts AS (
    SELECT a.account_id, a.account_number
    FROM accounts a
    WHERE a.customer_id = :customer_id
      AND (:'filter_account' = '' OR a.account_number = :'filter_account')
),
customer_legs AS (
    -- Completed work: linked by account ID (indexed).
    SELECT t.id, 'SOURCE' AS side
    FROM transactions t
    JOIN customer_accounts ca ON t.source_account_id = ca.account_id
    UNION ALL
    SELECT t.id, 'DESTINATION' AS side
    FROM transactions t
    JOIN customer_accounts ca ON t.destination_account_id = ca.account_id
    UNION ALL
    -- FAILED and REJECTED rows: linked by requested account number.
    SELECT t.id, 'SOURCE' AS side
    FROM transactions t
    JOIN customer_accounts ca
      ON t.requested_source_account = ca.account_number
    WHERE t.source_account_id IS NULL
    UNION ALL
    SELECT t.id, 'DESTINATION' AS side
    FROM transactions t
    JOIN customer_accounts ca
      ON t.requested_destination_account = ca.account_number
    WHERE t.destination_account_id IS NULL
),
customer_transactions AS (
    SELECT l.id,
           BOOL_OR(l.side = 'SOURCE') AS is_source,
           BOOL_OR(l.side = 'DESTINATION') AS is_destination
    FROM customer_legs l
    GROUP BY l.id
)
SELECT t.id AS internal_id,
       t.transaction_id,
       t.created_at,
       t.processed_at,
       t.transaction_type,
       t.status,
       CASE
           WHEN ct.is_source AND ct.is_destination THEN 'INTERNAL'
           WHEN ct.is_source THEN 'DEBIT'
           ELSE 'CREDIT'
       END AS direction,
       t.amount,
       t.requested_amount,
       t.channel,
       COALESCE(sa.account_number, t.requested_source_account)
           AS source_account,
       COALESCE(da.account_number, t.requested_destination_account)
           AS destination_account,
       lf.error_category
FROM customer_transactions ct
JOIN transactions t ON t.id = ct.id
LEFT JOIN accounts sa ON sa.account_id = t.source_account_id
LEFT JOIN accounts da ON da.account_id = t.destination_account_id
LEFT JOIN LATERAL (
    SELECT f.error_category
    FROM failed_transactions f
    WHERE f.transaction_id = t.id
    ORDER BY f.failure_id DESC
    LIMIT 1
) lf ON TRUE
WHERE (:'filter_type' = '' OR t.transaction_type = :'filter_type')
ORDER BY t.created_at,
         t.id;
-- @end


-- ============================================================
-- Report 6 (admin): Transaction amount by customer, account and type
-- SUCCESS transactions only. Each account side of a transaction is
-- one row: money out is a debit, money in a credit, so a transfer
-- appears under both accounts. GROUPING SETS add a subtotal row per
-- customer and one grand total row (ADR-029).
-- Filters: filter_type, filter_customer, filter_account.
-- ============================================================

\echo
\echo '=== Report 6: Transaction amount by customer, account and type ==='

-- @report amount_by_customer_account
:explain_prefix
WITH legs AS (
    SELECT t.source_account_id AS account_id,
           t.transaction_type,
           t.amount AS debit_amount,
           CAST(0 AS NUMERIC(19, 2)) AS credit_amount
    FROM transactions t
    WHERE t.status = 'SUCCESS'
      AND t.source_account_id IS NOT NULL
      AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
    UNION ALL
    SELECT t.destination_account_id AS account_id,
           t.transaction_type,
           CAST(0 AS NUMERIC(19, 2)) AS debit_amount,
           t.amount AS credit_amount
    FROM transactions t
    WHERE t.status = 'SUCCESS'
      AND t.destination_account_id IS NOT NULL
      AND (:'filter_type' = '' OR t.transaction_type = :'filter_type')
)
SELECT CASE GROUPING(c.customer_id, a.account_number, l.transaction_type)
           WHEN 0 THEN 'DETAIL'
           WHEN 3 THEN 'CUSTOMER TOTAL'
           ELSE 'GRAND TOTAL'
       END AS row_type,
       c.customer_id,
       c.full_name AS customer_name,
       a.account_number,
       l.transaction_type,
       COUNT(*) AS transaction_count,
       SUM(l.debit_amount) AS debit_amount,
       SUM(l.credit_amount) AS credit_amount,
       SUM(l.credit_amount) - SUM(l.debit_amount) AS net_amount
FROM legs l
JOIN accounts a ON a.account_id = l.account_id
JOIN customers c ON c.customer_id = a.customer_id
WHERE (:'filter_customer' = ''
       OR a.customer_id = CAST(NULLIF(:'filter_customer', '') AS bigint))
  AND (:'filter_account' = '' OR a.account_number = :'filter_account')
GROUP BY GROUPING SETS (
    (c.customer_id, c.full_name, a.account_number, l.transaction_type),
    (c.customer_id, c.full_name),
    ()
)
ORDER BY GROUPING(c.customer_id),
         c.customer_id,
         GROUPING(a.account_number),
         a.account_number,
         l.transaction_type;
-- @end

-- ============================================================
-- End of reports
-- ============================================================
