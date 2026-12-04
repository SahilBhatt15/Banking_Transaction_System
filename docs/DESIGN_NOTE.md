# Design Note

Multi-Threaded Banking Transaction Processing System

This note explains:
- transaction boundaries;
- locking;
- idempotency;
- index choices.

These are the four topics required by assignment section 10. Detailed
reasoning for each decision is in ARCHITECTURE_DECISIONS.md (ADR
numbers are given in brackets). Every claim about behaviour below is
backed by an automated test or a measured result.

## 1. Processing Flow

```
request -> validate -> claim ID (T1) -> financial work (T2) -> SUCCESS
              |              |                  |
              |              |                  +-- exception: rollback T2,
              |              |                      record FAILED (T3)
              |              +-- ID exists: duplicate result, no T2
              +-- invalid: record REJECTED (TR), no account touched
```

Workers come from a bounded ThreadPoolExecutor [ADR-011, ADR-021]:
- Fixed worker count and a bounded queue.
- submit() blocks when the queue is full (backpressure), so a burst
  of requests cannot exhaust memory and no request is dropped.
- HikariCP allows at most 20 database connections [ADR-012].

## 2. Transaction Boundaries [ADR-007, ADR-019]

Each request uses up to three short database transactions. All of
them run at READ COMMITTED with REQUIRES_NEW propagation.

| Transaction | Contents | Why it is separate |
|---|---|---|
| T1 Claim | INSERT the transaction row as PROCESSING, then commit | The claim must survive a later rollback, so a retry is still recognised as a duplicate |
| T2 Financial | Lock accounts, check rules, update balances, write the transaction details, set SUCCESS, write the audit row, then commit | All money movement and the SUCCESS status commit together, or not at all |
| T3 Outcome (failure only) | Set FAILED, insert the failed_transactions row and the audit row | The failure record must survive the rollback of T2 |
| TR Rejection | Insert the REJECTED row, the failure row and the audit row | Invalid input never reaches T1 or T2 [ADR-020] |

Consequences:
- A transfer's debit and credit are atomic.
  TransferAtomicityTest.shouldRollBackDebitWhenCreditFails forces a
  failure after the debit; neither balance changes.
- SUCCESS is returned only after T2 has committed.
- A row can stay PROCESSING only if T2 did not commit. Balance updates
  and the SUCCESS status are in the same commit, so a PROCESSING row
  never has money movement. See section 7.

## 3. Locking [ADR-008, ADR-009]

The approach is pessimistic row locking with SELECT ... FOR UPDATE
inside T2.

1. The account ID is resolved by account number without a lock.
2. The row is locked by ID. PostgreSQL waits for any other holder,
   then returns the latest committed row version.
3. Status and balance are checked on that locked row. The new
   balance is written, and the lock is held until commit.

How this prevents the three problems named in assignment section 6.2:

| Problem | Prevention |
|---|---|
| Lost update | The read-check-write sequence for one account is serialized by the row lock. A second worker reads only after the first commits. |
| Dirty outcome | READ COMMITTED never reads uncommitted data. A failed T2 rolls back completely. SUCCESS is reported only after commit. |
| Negative balance | The sufficient-balance check uses the locked, current balance. The schema also has CHECK (balance >= 0) as a last line of defence. |

**Transfers** lock both rows in ascending account_id order, whatever
the transfer direction. Concurrent A-to-B and B-to-A transfers
request the locks in the same order, so neither can hold one lock
while waiting for the other.

Evidence:
- The mandatory scenario (10,000 balance; concurrent withdrawals of
  7,000 and 5,000) passes 20 out of 20 repetitions, with exactly one
  withdrawal succeeding. Both orderings were observed.
- Mutation checks (temporarily breaking the code to confirm that the
  tests detect it):

  | Code change | Result |
  |---|---|
  | FOR UPDATE removed | Lost deposits (1,500 or 1,600 instead of 2,000) |
  | FOR UPDATE removed, mandatory scenario | Both withdrawals succeeded in 20 of 20 runs |
  | Transfer locks taken source-first | PostgreSQL detected deadlocks in 4 of 5 runs |

**Why not optimistic locking?** Under contention on a hot account,
optimistic locking needs retry loops. Pessimistic locking with a
short T2 is simpler and gives a deterministic result.

## 4. Idempotency [ADR-010, ADR-018]

Enforced at two levels, as required by section 6.3:

- **Database:** UNIQUE (transaction_id).
- **Application:** T1 runs

      INSERT ... ON CONFLICT (transaction_id) DO NOTHING RETURNING id

  If no row is returned, the ID already exists. The service then
  compares the stored validated details with the new request:

| Existing row | Result for the repeated request | Balance effect |
|---|---|---|
| Completed, same details | Original status replayed (duplicate=true) | None |
| Still PROCESSING | REJECTED / DUPLICATE_TRANSACTION | None |
| Different details | REJECTED / DUPLICATE_TRANSACTION | None |

Notes:
- ON CONFLICT does not raise an error, so T1 is never aborted by a
  duplicate.
- When two workers insert the same ID at the same moment, PostgreSQL
  makes the second wait for the first to commit, then reports a
  conflict.
- Exactly one request can reach T2.
- Rejected requests store a NULL transaction_id and do not consume
  the ID, so a corrected request can still use it [ADR-020].

Evidence:
- DepositProcessingTest.shouldCreditOnceWhenSameIdIsSubmittedConcurrently
  (repeated 3 times): ten threads submit the same ID, exactly one
  credits the account, and the other nine are duplicates.
- TransactionClaimServiceTest.shouldAllowExactlyOneClaimUnderConcurrency.
- RejectionProcessingTest.shouldAllowCorrectedRequestToReuseRejectedId.
- Benchmark: 983 duplicates per run, with the money total identical
  across all four runs.

## 5. Status Mapping [ADR-018]

| Status | Meaning | Categories |
|---|---|---|
| REJECTED | Input fails validation; no account is touched | INVALID_TRANSACTION_ID, INVALID_TRANSACTION_TYPE, INVALID_AMOUNT, INVALID_CHANNEL, INVALID_ACCOUNT, SAME_ACCOUNT_TRANSFER, DUPLICATE_TRANSACTION |
| FAILED | Valid request that cannot complete; T2 rolled back | ACCOUNT_NOT_FOUND, ACCOUNT_INACTIVE, INSUFFICIENT_BALANCE, BALANCE_LIMIT_EXCEEDED, DATABASE_ERROR, INTERNAL_ERROR |
| SUCCESS | T2 committed | - |

Every FAILED and REJECTED outcome writes:
- a failed_transactions row with the category and the full reason;
- a transaction_audit row with the thread name and duration.

## 6. Index Choices

Each index is justified by a query it serves. "Verified" means the
index appeared in a measured EXPLAIN ANALYZE plan
(PERFORMANCE_ANALYSIS.md, section 9).

| Index | Serves | Evidence |
|---|---|---|
| uq_transaction_id (unique) | Idempotency claim and duplicate lookup | Enforced by idempotency tests |
| uq_accounts_number (unique) | Account lookup by number, on every request | Required for correctness: one account per number |
| idx_accounts_customer_id | Report 5: a customer's accounts | Verified: bitmap index scan |
| idx_transactions_source_account, idx_transactions_destination_account | Report 5 and account history; foreign key lookups | Verified: bitmap index scans, under 0.5 ms each |
| idx_transactions_created_at | Report 3 date ranges | Verified: index scan for a narrow range (0.062 ms). Seq scan for a range matching 94% of rows, the correct planner choice |
| idx_failed_transaction_id, idx_audit_transaction_id | Foreign key joins from failure and audit rows to transactions | idx_failed_transaction_id verified in Report 5 |
| idx_transactions_status | Rare-status lookups, such as finding stale PROCESSING rows | Not used by the reports: SUCCESS is 94% of rows, so the filter is not selective |
| idx_failed_error_category | Filtering failures by category | Not used by Report 2, which reads all 2,787 failure rows |
| idx_transactions_requested_source, idx_transactions_requested_destination (partial: WHERE the account ID IS NULL) | Report 5: FAILED and REJECTED rows, which keep only the requested account number | Verified: Report 5 went from 18.5 ms to 5.6 ms on identical data. Index sizes 152 kB and 160 kB |

The partial indexes were added by migration 001
(PERFORMANCE_ANALYSIS.md, section 10).
- Trade-off: every claim insert adds an entry to both indexes, because
  the account IDs are still NULL at claim time.
- That write cost was not measurable in the benchmark: the
  differences were within the 10.6% run-to-run variation.

Reports that aggregate the whole table (Reports 1, 2 and 4) read
every row by necessity. At much larger volumes, a periodically
refreshed summary table would be the usual approach.

## 7. Logging [ADR-013, ADR-023]

Every completion line contains:
- timestamp, thread name, transaction ID;
- operation, masked source and destination accounts, channel, amount;
- result, error category, duration.

Account numbers are masked to the last four characters. Failure
reasons can contain the full account number and balance, so they are
stored in failed_transactions but not logged. Levels:

| Level | Used for |
|---|---|
| DEBUG | Row lock acquisition, with wait time |
| INFO | SUCCESS outcomes and duplicate results |
| WARN | FAILED and REJECTED outcomes |
| ERROR | Database or internal errors, and failure-recording errors |

Genuine samples: samples/logs/.

## 8. Known Limitation: Orphan PROCESSING Rows (RISK-007)

**When it happens.** A row stays PROCESSING if:
- the process stops after T1 but before T2 or T3 completes; or
- T3 itself fails.

**Impact.**
- No money moves: balances and SUCCESS commit together in T2.
- A retry with the same ID receives REJECTED / DUPLICATE_TRANSACTION
  (in progress). It cannot cause a double debit; the request stays
  unresolved.
- None occurred in testing: every benchmark run ended with 0
  PROCESSING rows.

**Not implemented: automatic reconciliation.** It is not required by
the assignment, and a safe version needs an operational policy:
- how old a row must be before it counts as stale;
- whether it is marked FAILED or reprocessed.

Stale rows can be found with:

    SELECT id, transaction_id, created_at
    FROM transactions
    WHERE status = 'PROCESSING'
      AND created_at < CURRENT_TIMESTAMP - INTERVAL '5 minutes';

This selective filter is the intended use of idx_transactions_status.
Because a PROCESSING row never has balance changes, marking it FAILED
(category DATABASE_ERROR) is safe.

## 9. Other Limitations

- processed_at and accounts.updated_at use clock_timestamp(), the
  actual time of the write (RISK-005, resolved).
  - created_at keeps CURRENT_TIMESTAMP. It is set by the
    single-statement claim transaction, so the transaction start time
    and the write time are the same moment.
  - A timestamp records when the row was written. The COMMIT follows
    a few milliseconds later.
- Single application instance. Locking and idempotency are in the
  database, so several instances would remain correct, but this was
  not tested.
- Requests come from the seeded simulator. A JSON API and web UI
  exist for local presentation only [ADR-024]: no authentication,
  127.0.0.1 only, benchmark database only.
- All data is synthetic.
