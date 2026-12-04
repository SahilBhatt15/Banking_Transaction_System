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
