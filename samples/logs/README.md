# Sample Structured Logs

## Source

transaction-processing.log was captured from a real run on
2026-12-04. Nothing was edited or written by hand.

Run settings:
- 300 simulated requests, 4 workers.
- banking_benchmark_db: 20 accounts, 2 of them inactive, 3,000.00
  each.
- Service logging at DEBUG.

Command:

    mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark" "-Dspring-boot.run.arguments=--benchmark.run=true --benchmark.requests=300 --benchmark.workers=4 --benchmark.warmup-requests=0 --benchmark.accounts=20 --benchmark.inactive-accounts=2 --benchmark.initial-balance=3000.00 --benchmark.output-dir=target/sample-run --logging.level.com.banking.transaction.service=DEBUG --logging.file.name=target/sample-run/full-run.log"

The file contains every line written by the service package
(c.b.t.s.) during that run: 705 of 1,018 lines. The other lines are
Spring Boot startup and shutdown messages, which include local
machine paths, so they were left out. The selection was made with
this filter, and no line was changed:

    Get-Content target/sample-run/full-run.log | Where-Object { $_ -match '\] c\.b\.t\.s\.' }

The run passed every benchmark correctness check:
- 197 SUCCESS, 101 FAILED and 2 REJECTED responses;
- 9 duplicates;
- 0 errors.

## Contents

| Event | Lines | Level |
|---|---:|---|
| ACCOUNT_LOCKED (row lock acquired, with wait time) | 405 | DEBUG |
| TRANSACTION_COMPLETED, status=SUCCESS | 191 | INFO |
| DUPLICATE_TRANSACTION, replayed SUCCESS | 6 | INFO |
| DUPLICATE_TRANSACTION, replayed FAILED / ACCOUNT_INACTIVE | 3 | INFO |
| TRANSACTION_COMPLETED, FAILED / INSUFFICIENT_BALANCE | 51 | WARN |
| TRANSACTION_COMPLETED, FAILED / ACCOUNT_INACTIVE | 45 | WARN |
| TRANSACTION_COMPLETED, FAILED / ACCOUNT_NOT_FOUND | 2 | WARN |
| TRANSACTION_COMPLETED, status=REJECTED | 2 | WARN |
| ERROR level | 0 | - |
| Total | 705 | |

The lines reconcile with the run's response counts:
- SUCCESS: 191 + 6 replays = 197.
- FAILED: 98 + 3 replays = 101.
- REJECTED: 2.

## Field Mapping (assignment section 6.4)

| Required field | Log field |
|---|---|
| Timestamp | Line prefix, ISO-8601 with offset |
| Transaction ID | transactionId |
| Relevant account identifier | sourceAccount, destinationAccount (masked: ****0013) |
| Thread | [txn-worker-N] |
| Operation | type |
| Result | status |
| Duration | durationMs |
| Error category | errorCategory |

Example lines from the file (prefix shortened here):

    2026-12-04T22:38:07.993+05:30  INFO ... [txn-worker-3] c.b.t.s.TransactionProcessingService : event=TRANSACTION_COMPLETED transactionId=BMK-002 type=WITHDRAWAL sourceAccount=****0006 destinationAccount=- channel=INTERNET_BANKING amount=1685.30 status=SUCCESS durationMs=24
    ... WARN ... event=TRANSACTION_COMPLETED transactionId=BMK-020 type=WITHDRAWAL sourceAccount=****0013 destinationAccount=- channel=MOBILE_BANKING amount=2508.95 status=FAILED errorCategory=INSUFFICIENT_BALANCE durationMs=6
    ... WARN ... event=TRANSACTION_COMPLETED transactionId=BMK-023 sourceAccount=- destinationAccount=****0008 status=REJECTED errorCategory=INVALID_CHANNEL reason="Unsupported transaction channel" durationMs=0

## Sensitive Data

- Account numbers are masked to the last four characters.
- Balances are never logged. FAILED reasons can contain the full
  account number and balance, so they are kept only in the
  failed_transactions table.
- No credentials appear. The file was checked for the full account
  number prefix, "Available balance" and local user paths: 0 matches.
