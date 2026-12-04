# Performance Analysis

## 1. Source of Figures

Every number in this document was measured by BenchmarkRunner. None
are estimated.

- Raw report: benchmark-results/benchmark-20261204-222437.md
- Session date: 2026-12-04
- Command:

      mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark" "-Dspring-boot.run.arguments=--benchmark.run=true"

## 2. Environment

| Item | Value |
|---|---|
| Machine | Developer laptop, Windows 11, 16 logical processors |
| Java | Eclipse Adoptium 21.0.13.1, max heap 7992 MB |
| Database | PostgreSQL 17.12, on the same machine (localhost) |
| Connection pool | HikariCP, maximum 20 connections |
| Isolation | READ COMMITTED; pessimistic row locks (SELECT FOR UPDATE) |
| Logging during runs | Service logging at ERROR level; all outcomes stored in database tables |

## 3. Workload

- 50,000 requests per run, from the same seed (20261204) in every run.
- Mix: 30% deposits, 30% withdrawals, 40% transfers. Also 2% invalid,
  2% exact duplicates and 1% unknown accounts.
- 1,000 accounts (20 inactive), each starting at 100,000.00.
- The database is reset to the identical state before each run.
- A 2,000-request warm-up run is executed first and is not timed.

## 4. Results

| Workers | Time (s) | TPS | Speed-up vs 1 worker | Efficiency per worker |
|---:|---:|---:|---:|---:|
| 1 | 78.23 | 639.2 | 1.00x | 100% |
| 5 | 23.11 | 2163.3 | 3.38x | 68% |
| 10 | 15.97 | 3130.7 | 4.90x | 49% |
| 20 | 14.68 | 3405.9 | 5.33x | 27% |

Speed-up = TPS / 639.2. Efficiency = speed-up / workers.

Increase from each step to the next:

| Step | TPS gain |
|---|---:|
| 1 to 5 workers | +238% |
| 5 to 10 workers | +45% |
| 10 to 20 workers | +9% |

## 5. Correctness Under Load

All four runs passed every check:

- Execution errors: 0.
- PROCESSING rows remaining: 0.
- Negative balances: 0.
- One response per request.
- Money conservation: final total = initial total + successful
  deposits - successful withdrawals.

The final total was identical in all four runs: 99,205,535.11 from an
initial 100,000,000.00.

| Workers | Success | Failed | Rejected | Duplicates |
|---:|---:|---:|---:|---:|
| 1 | 47176 | 1819 | 1005 | 983 |
| 5 | 47175 | 1819 | 1006 | 983 |
| 10 | 47175 | 1819 | 1006 | 983 |
| 20 | 47174 | 1819 | 1007 | 983 |

### Why the counts differ by one or two between runs

- Failed is constant at 1,819, and the duplicate count is constant
  at 983.
- Every time Success drops by one, Rejected rises by one, while the
  final money total stays the same.
- This matches the duplicate policy (ADR-018):
  - A duplicate that arrives after its original has completed
    replays SUCCESS.
  - A duplicate that arrives while its original is still in progress
    receives REJECTED / DUPLICATE_TRANSACTION.
- With more workers, the original and its duplicate are more likely
  to be in flight at the same time. Neither outcome has financial
  impact, which is why the total does not change.

Insufficient-balance failures were not observed in practice, because
the starting balances (100,000.00) are much larger than the amounts
(at most 5,000.00). Failed results come from inactive and unknown
accounts, which do not depend on execution order.

## 6. Why Throughput Stops Improving

The assignment asks why increasing the thread count may stop
improving throughput.

Observed: TPS rises steeply up to 5 workers, more slowly up to 10, and
only 9% from 10 to 20. Efficiency per worker falls from 100% to 27%.

The causes below are consistent with the design and the
measurements. Items marked (hypothesis) have not yet been
independently measured. They should be confirmed with PostgreSQL
statistics, such as pg_stat_activity wait events, before final
submission.

1. **Commit and WAL flush cost (hypothesis, likely dominant).**
   - Each successful request performs two committed transactions: the
     ID claim and the financial work (ADR-019).
   - A failed request performs three: claim, rolled-back work, and the
     outcome record.
   - At 3,400 TPS that is roughly 7,000 or more commits per second.
     Every commit must flush the write-ahead log to disk.
   - PostgreSQL groups concurrent commits, which explains part of the
     early gain, but disk flush throughput is a shared ceiling.

2. **Database and application share one machine (hypothesis).**
   - PostgreSQL backends, the JVM worker threads and the operating
     system compete for the same 16 logical processors and the same
     disk.

3. **Connection pool ceiling (by design).**
   - HikariCP allows 20 connections. At 20 workers every worker can
     hold a connection, so the pool is at capacity.
   - Beyond 20 workers, extra threads would only wait for a connection
     and could not add throughput.

4. **Row lock contention (expected to be low here).**
   - With 1,000 accounts and random selection, two concurrent requests
     rarely touch the same account.
   - With fewer accounts (hot accounts), SELECT FOR UPDATE waits would
     serialize work and the plateau would come earlier. The mandatory
     concurrency tests show this serialization on purpose.

5. **Fixed per-request round trips.**
   - Each request makes several sequential database round trips:
     claim insert, account lookups, locks, updates, status update,
     audit insert and commit.
   - With 1 worker, each request takes about 1.56 ms on average
     (78.23 s / 50,000), almost all of it waiting on the database.
   - This waiting is why adding the first few workers helps so much:
     while one worker waits, others can use the database.

## 7. Possible Improvements (Not Implemented)

These would trade simplicity or auditability for throughput. They are
listed for discussion only.

- Batch several audit inserts, or write audit rows asynchronously.
  Trade-off: the audit trail is no longer written in the same
  transaction as the outcome.
- Merge the ID claim into the financial transaction. Trade-off: this
  loses the guarantee that the claim survives a rollback (ADR-019).
- Run PostgreSQL on a separate machine or on faster storage.
- Tune the pool size together with the worker count, with
  measurements for each setting.

## 8. Pending

- Confirm the hypotheses in section 6 with PostgreSQL wait-event
  sampling during a run.
- EXPLAIN ANALYZE for the mandatory SQL reports (separate milestone).

## 9. SQL Reports and Query Plans (SQL-06 to SQL-11)

Date: 2026-12-04

The five reports are in database/reports.sql. The same file prints
the execution plans when run with
-v "explain_prefix=EXPLAIN (ANALYZE, BUFFERS)", so the analyzed
queries are exactly the delivered ones.

Data: benchmark_db after the official 20-worker run.
- 49,017 transactions, 2,787 failure rows, 1,000 accounts.
- Statistics were fresh: autoanalyze ran at 22:25, after the run.
- All buffers were shared hits (data in memory), so these timings
  exclude disk reads.

Raw output:
- benchmark-results/reports-20261204.txt (customer_id=440,
  min_transactions=85)
- benchmark-results/explain-20261204.txt

### 9.1 Report Output Cross-Checks

| Check | Calculation | Result |
|---|---|---|
| Money | 100,000,000.00 + 34,294,469.95 successful deposits - 35,088,934.84 successful withdrawals (Report 3) | 99,205,535.11, equal to the benchmark final total |
| Rows | 46,230 SUCCESS (Report 3) + 1,782 FAILED + 1,005 REJECTED (Report 2) | 49,017, equal to the transactions row count |
| Responses | 47,174 SUCCESS responses - 944 duplicate replays of SUCCESS | 46,230 SUCCESS rows |

### 9.2 Plan Summary

| Report | Execution time | Main access path | Index used |
|---|---:|---|---|
| 1 Top 10 accounts | 142.2 ms | Two seq scans of transactions, hash aggregate, top-N heapsort | pk_customers (980 lookups) |
| 2 Failures by reason | 7.9 ms | Seq scans + hash join failed_transactions to transactions | none (all failure rows needed) |
| 3 Daily amount, 31-day range | 34.7 ms | Seq scan, 46,230 of 49,017 rows match | none (correct choice) |
| 3 Daily amount, 1-day range with no data | 0.062 ms | Index scan | idx_transactions_created_at |
| 4 Accounts over N | 59.9 ms | Parallel seq scans (2 workers), partial + final hash aggregate | none |
| 5 Customer history | 23.1 ms | Bitmap index scans for completed rows; seq scans for failed rows | idx_accounts_customer_id, idx_transactions_source_account, idx_transactions_destination_account, pk_transactions, pk_accounts, idx_failed_transaction_id |

### 9.3 Analysis

**Report 5, customer history (most important: an interactive,
per-customer query).**
- The customer's 10 accounts are found with idx_accounts_customer_id.
- Completed transactions are found with the source and destination
  account indexes: 33 and 31 heap rows, under 0.5 ms each.
- Each of the 659 result rows then uses primary key lookups for the
  transaction and both accounts, and idx_failed_transaction_id for the
  failure category.
- The remaining cost: FAILED and REJECTED rows have NULL account IDs
  (ADR-019), so they are matched by requested account number. That
  column has no index, so two seq scans read about 16,600 rows each
  and keep 11 and 18 rows. These two scans take about 14 ms of the
  23 ms.
- Possible improvement (not applied; schema change):

      CREATE INDEX idx_transactions_requested_source
          ON transactions (requested_source_account)
          WHERE source_account_id IS NULL;

  and the same for the destination. The partial index stays small
  because it covers only rows without a linked account.
  Trade-off: every insert into transactions pays a little extra to
  maintain the index.

**Report 3, daily amount by type: the planner chooses by selectivity.**
- All benchmark data is from one day, so the default 31-day range
  matches 94% of the rows. A seq scan is cheaper than reading 46,000
  rows through an index, and the planner chose it.
- With a range that matches no rows, the same query uses
  idx_transactions_created_at and finishes in 0.062 ms.
- This shows the index is usable, and that the planner decides from
  statistics, not from the mere existence of an index.

**Reports 1, 2 and 4: full aggregations.**
- These reports aggregate over all successful transactions or all
  failures, so reading the whole table is required. No index can avoid
  that; an index would only help with a selective filter.
- Report 4 used parallel workers (60 ms). Report 1 did not (142 ms),
  most of it in the hash aggregate over about 64,500 account legs.
- Report 1 sorts only the top 10 (top-N heapsort, 27 kB) and joins
  accounts and customers after aggregating, so the joins touch 980
  rows, not 64,500.
- At much larger volumes, a summary table or materialized view
  refreshed periodically would be the usual approach. It is not
  needed at 50,000 rows.

**idx_transactions_status is not used** by any report at this data
volume. SUCCESS is 94% of rows, so the status filter is not selective.
It would help a query for a rare status, such as PROCESSING rows
during reconciliation (RISK-007).

### 9.4 Verification

- ReportQueriesIntegrationTest (8 tests, test database) runs the
  exact blocks from reports.sql against data created through the
  processing service, and checks every figure by hand calculation:
  - ranking and tie-breaks;
  - failure deltas per category and status;
  - SUCCESS-only daily totals and an explicit date range;
  - "more than N" being strict (4 is not more than 4);
  - customer history with DEBIT, CREDIT and INTERNAL directions, and
    with FAILED and REJECTED attempts that have no account IDs.

## 10. Applied Index: Requested Account Numbers (Migration 001)

Date: 2026-12-04

The partial indexes proposed in section 9.3 were applied, at the
developer's request:
- database/migrations/001_requested_account_indexes.sql, run as
  postgres on all three databases;
- schema.sql, for new setups.

### 10.1 Report 5 Before and After (identical data)

Setup:
- Data: 49,017 transactions from
  benchmark-results/benchmark-20261204-225205.md.
- customer_id=1021, 659 result rows in both cases.
- Raw plans: benchmark-results/explain-index-20261204.txt.

| | Before | After |
|---|---:|---:|
| Execution time, median of 5 runs | 18.5 ms | 5.6 ms |
| Failed-row lookup, source side | Bitmap scan of 19,741 rows (source_account_id IS NULL) | Index scan on idx_transactions_requested_source, 1 row per account |
| Failed-row lookup, destination side | Seq scan, 16,921 rows read | Index scan on idx_transactions_requested_destination, 2 rows per account |

Index sizes:
- idx_transactions_requested_source: 152 kB.
- idx_transactions_requested_destination: 160 kB.
- For comparison, the full idx_transactions_source_account is
  1,216 kB.

### 10.2 Write Cost

How the cost arises:
- The claim (T1) inserts each row with both account IDs NULL, so
  every new row is added to both partial indexes.
- When T2 sets the IDs, the new row version no longer matches the
  index predicate.
- The cost is therefore two extra index insertions per request.

Measured with the same benchmark, without and with the indexes:

| Workers | Without (225205) | With (230451) | Change |
|---:|---:|---:|---:|
| 1 | 635.5 | 623.1 | -2.0% |
| 5 | 2,223.7 | 2,210.0 | -0.6% |
| 10 | 3,130.6 | 2,958.6 | -5.5% |
| 20 | 3,765.9 | 3,771.9 | +0.2% |

Conclusion:
- The differences go in both directions.
- They are within the run-to-run variation already observed without
  any change: 3,405.9 compared with 3,765.9 TPS at 20 workers
  (benchmark-20261204-222437 compared with 225205), a 10.6%
  difference.
- The write cost is therefore not measurable at this scale. This
  does not mean it is zero.
- Both runs passed every correctness check.

### 10.3 Note on Run-to-Run Variation

Three sessions on the same machine gave these TPS figures at 20
workers:
- 3,405.9;
- 3,765.9;
- 3,771.9.

Single benchmark runs should therefore be compared with care. Section
4 keeps the first official session unchanged.

## 11. Run From the Presentation UI (2026-12-05)

The same benchmark procedure, started from the Simulation tab
(ADR-024): 50,000 requests, warm-up first, reset before each run.

| Workers | Time | TPS | Speedup vs 1 |
|---:|---:|---:|---:|
| 1 | 91.3 s | 547.8 | 1.00x |
| 5 | 25.1 s | 1,995.6 | 3.64x |
| 10 | 18.3 s | 2,730.5 | 4.98x |
| 20 | 15.5 s | 3,218.8 | 5.88x |

- All correctness checks passed in every run.
- The numbers are 6 to 14% below the command-line benchmark in the
  README (639, 2,163, 3,131 and 3,406 TPS). Possible causes, not
  measured: the web server shares the JVM, and other applications
  were open on the machine. Run-to-run variation of 10.6% was measured
  earlier at 20 workers. This single run is a demonstration, not a
  replacement for the command-line results.
- The shape is the same: the largest gain is from 1 to 5 workers, and
  each further step adds less.

## 12. Automated Worker Comparison (2026-12-05)

The comparison can now be repeated as a JUnit test (ADR-026):

    mvn test -Pperformance

It uses the settings in application-benchmark.properties (50,000
requests, seed 20261204, 2,000 warm-up requests), asserts correctness
for every run, and writes a report to target/performance-results/.

First run, measured on the same machine (test time 138.7 s, BUILD
SUCCESS). Source: target/performance-results/performance-20261205-023049.md
(not committed; target/ is a build directory).

| Workers | Time | TPS | Speedup vs 1 worker |
|---:|---:|---:|---:|
| 1 | 79.8 s | 626.4 | 1.00x |
| 5 | 22.1 s | 2,260.1 | 3.61x |
| 10 | 17.1 s | 2,921.3 | 4.66x |
| 20 | 13.2 s | 3,786.9 | 6.05x |

- Every run: final total 99,205,535.11 equal to the expected total,
  0 negative balances, 0 PROCESSING rows, 0 execution errors, 983
  duplicates, 1,819 FAILED. SUCCESS + REJECTED was 48,181 in every
  run (47,174 to 47,176 SUCCESS; see Phase 17.1 in
  DEVELOPMENT_PROGRESS.md for why the split varies).
- Compared with the README figures (639, 2,163, 3,131, 3,406 TPS)
  this run is between 7% lower (10 workers) and 11% higher
  (20 workers). Run-to-run variation of this size was already
  documented (10.6% at 20 workers). The README figures are not
  replaced by a single run.
- The test asserts only that 20 workers are faster than 1; it has no
  fixed TPS threshold, so a slower machine does not fail it.
## 13. 100,000 Requests per Run (2026-12-05)

The assignment says 50,000 or more transactions. The same automated
test was run with twice the requests:

    mvn test -Pperformance "-Dbenchmark.requests=100000"

Test time 271.1 s, BUILD SUCCESS. The test asserts that every run
answered exactly 100,000 requests. Source:
benchmark-results/performance-100k-20261205-035706.md (a copy of the
report from target/performance-results/).

This run already includes the Phase 19 code: the locking query joins
customers to read the KYC status (ADR-027). The seeded workload uses
the same four channels as before, so it is the same kind of workload.

| Workers | Time | TPS | Speedup vs 1 worker |
|---:|---:|---:|---:|
| 1 | 160.7 s | 622.4 | 1.00x |
| 5 | 44.3 s | 2,256.9 | 3.63x |
| 10 | 32.4 s | 3,090.9 | 4.97x |
| 20 | 27.7 s | 3,609.2 | 5.80x |

- Every run: initial total 100,000,000.00, final total 100,170,817.90
  equal to the expected total, 0 negative balances, 0 PROCESSING
  rows, 0 execution errors, 1,949 duplicates, 3,644 FAILED.
  SUCCESS + REJECTED was 96,356 in every run (94,277 to 94,279
  SUCCESS), for the reason given in section 12.
- TPS stays in the same range as with 50,000 requests (section 12:
  626, 2,260, 2,921, 3,787). Doubling the requests roughly doubles
  the time; throughput does not fall as the tables grow to 100,000
  transactions per run.
- The 1-worker figure (622.4) is within 1% of the 50,000-request runs
  (626.4 and 639), so the extra join in the locking query has no
  visible cost at this scale.
- The UI Simulation tab accepts up to 200,000 requests per run
  (ui.simulation.max-requests); 100,000 was verified with the test
  above, not through the UI.
