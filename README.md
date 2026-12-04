# Multi-Threaded Banking Transaction Processing System

## Project Overview

A Java-based banking transaction processing system developed as part of the Newgen Software technical assignment.

The project processes deposits, withdrawals, transfers and UPI payments concurrently
while ensuring financial accuracy, thread safety, database consistency,
idempotency and auditability.

## Project Objectives

- Implement deposit, withdrawal, and account-to-account transfer operations.
- Ensure safe concurrent transaction processing.
- Prevent duplicate financial transactions.
- Maintain transaction history, audit records, and failure details.
- Implement automated unit and integration tests.
- Process at least 50,000 simulated transactions.
- Compare performance using 1, 5, 10, and 20 worker threads.
- Implement mandatory SQL reports and query optimization.

## Results at a Glance

All figures are measured. Sources: benchmark-results/ and
docs/PERFORMANCE_ANALYSIS.md.

| Item | Result |
|---|---|
| Automated tests | 281 tests, 0 failures, 0 skipped (plus the performance test, run separately) |
| Mandatory scenario (10,000 balance; withdrawals of 7,000 and 5,000 at the same time) | Exactly one succeeds, in 20 of 20 repetitions |
| Benchmark, 50,000 requests per run | 639 TPS with 1 worker; 2,163 with 5; 3,131 with 10; 3,406 with 20 |
| Performance test, 100,000 requests per run | 622 TPS with 1 worker; 2,257 with 5; 3,091 with 10; 3,609 with 20 (PERFORMANCE_ANALYSIS.md, section 13) |
| Correctness under load | Money conserved, 0 negative balances, 0 PROCESSING rows, in all four runs |

## Selected Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 LTS | Core application development |
| Spring Boot 3.5 | Application framework; a web server runs only in the ui profile |
| HTML, CSS, JavaScript | Local presentation UI; no framework, no CDN |
| Apache Maven | Dependency and build management |
| PostgreSQL 17.12 | Relational database |
| Spring JDBC (JdbcTemplate) | Database access; no JPA |
| HikariCP | Database connection pooling |
| ThreadPoolExecutor | Bounded concurrent transaction processing |
| SLF4J and Logback | Structured logging |
| JUnit 5 and Mockito | Automated testing |
| Git | Version control |

## Documentation

| Document | Contents |
|---|---|
| [docs/DESIGN_NOTE.md](docs/DESIGN_NOTE.md) | Transaction boundaries, locking, idempotency, index choices, limitations |
| [docs/ARCHITECTURE_DIAGRAM.md](docs/ARCHITECTURE_DIAGRAM.md) | Component, sequence and environment diagrams |
| [docs/ER_DIAGRAM.png](docs/ER_DIAGRAM.png) | Entity relationship diagram |
| [docs/PERFORMANCE_ANALYSIS.md](docs/PERFORMANCE_ANALYSIS.md) | Benchmark results, throughput analysis, query plans |
| [docs/ARCHITECTURE_DECISIONS.md](docs/ARCHITECTURE_DECISIONS.md) | Architecture decision records ADR-001 to ADR-029 |
| [docs/screenshots/](docs/screenshots/) | Screenshots of the presentation UI |
| [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md) | Risks and their status |
| [docs/REQUIREMENTS_CHECKLIST.md](docs/REQUIREMENTS_CHECKLIST.md) | Requirement traceability |
| [samples/logs/](samples/logs/) | Genuine structured log samples |

## Project Structure

```
database/
  schema.sql         DDL: tables, keys, CHECK and UNIQUE constraints, indexes
  permissions.sql    Per-database user privileges
  seed.sql           Synthetic seed data (development database)
  reports.sql        The five mandatory reports (also prints EXPLAIN plans)
src/main/java/com/banking/transaction/
  model/             Requests, results, entities, enums
  exception/         Custom exceptions (InsufficientBalanceException, ...)
  repository/        JDBC repositories (SELECT ... FOR UPDATE, ON CONFLICT)
  service/           Validation, ID claim, transaction processing
  concurrency/       Bounded executor with blocking backpressure
  simulator/         Seeded, reproducible workload generator
  benchmark/         Benchmark runner, reset guard, report writer
  web/               JSON API for the presentation UI (ui profile only)
  util/              Constants and log masking
src/main/resources/static/
                     Presentation UI: index.html, app.css, app.js
benchmark-results/   Measured benchmark, report and EXPLAIN output
samples/logs/        Sample structured logs
```

## Assumptions

- Amounts are in INR with at most two decimal places. A valid amount
  is at least 0.01. Arithmetic uses BigDecimal, never floating point.
- Transaction types: DEPOSIT, WITHDRAWAL, TRANSFER.
- Channels: ATM, INTERNET_BANKING, MOBILE_BANKING, BRANCH.
- A deposit has only a destination account, a withdrawal only a
  source account, and a transfer both, which must differ.
- Status meaning (ADR-018):
  - REJECTED: invalid input, including insufficient data and
    same-account transfers.
  - FAILED: a valid request that cannot complete (unknown or
    inactive account, insufficient balance).
  - SUCCESS: committed.
- A repeated transaction ID never changes balances twice. If the
  original has completed with the same details, its outcome is
  replayed. If it is still in progress, or the details differ, the
  repeat gets REJECTED / DUPLICATE_TRANSACTION.
- A rejected request does not reserve its transaction ID, so a
  corrected request may reuse it (ADR-020).
- Requests come from the seeded simulator, or from the local
  presentation UI (ADR-024). The UI is for local use only: it has no
  login and listens on 127.0.0.1.
- All customer and account data is synthetic.

## Setup

### Prerequisites

- Java 21, Maven 3.9 or newer, PostgreSQL 17.
- psql on the PATH, or use its full path, for example
  "C:\Program Files\PostgreSQL\17\bin\psql.exe".

### 1. Create users and databases (once, as postgres)

There are three separate databases, so tests and benchmarks can
never touch development data (ADR-017, ADR-022).

```sql
-- psql -h localhost -U postgres
CREATE ROLE banking_user LOGIN;
CREATE ROLE banking_test_user LOGIN;
CREATE ROLE banking_benchmark_user LOGIN;

-- Set each password interactively; it is never written to a file.
\password banking_user
\password banking_test_user
\password banking_benchmark_user

CREATE DATABASE banking_db;
CREATE DATABASE banking_test_db;
CREATE DATABASE banking_benchmark_db;
```

### 2. Create the schema and grant privileges (in each database)

```powershell
$psql = "C:\Program Files\PostgreSQL\17\bin\psql.exe"
foreach ($db in "banking_db", "banking_test_db", "banking_benchmark_db") {
    & $psql -h localhost -U postgres -d $db -f database/schema.sql
    & $psql -h localhost -U postgres -d $db -f database/permissions.sql
}
# Databases created before a migration (schema.sql already includes both):
#   & $psql -h localhost -U postgres -d $db -f database/migrations/001_requested_account_indexes.sql
#   & $psql -h localhost -U postgres -d $db -v ON_ERROR_STOP=1 -f database/migrations/002_frozen_kyc_upi.sql
# Optional synthetic seed data, development database only:
& $psql -h localhost -U postgres -d banking_db -f database/seed.sql
```

### 3. Provide passwords through environment variables

Passwords are read only from environment variables. They are never in
source control (ADR-015). Enter them without echoing:

```powershell
$env:BANKING_TEST_DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "banking_test_user password" -AsSecureString)).Password
$env:BANKING_BENCHMARK_DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "banking_benchmark_user password" -AsSecureString)).Password
$env:BANKING_DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "banking_user password" -AsSecureString)).Password
```

## Running

### Tests

```powershell
mvn test
```

- Uses banking_test_db. Every test removes its own rows, so the
  database is empty afterwards.
- BenchmarkRunnerIntegrationTest runs only when
  BANKING_BENCHMARK_DB_PASSWORD is set; otherwise it is reported as
  skipped. It resets banking_benchmark_db by design.

### Performance comparison as a test (about 2.5 minutes)

```powershell
mvn test -Pperformance
```

- Runs only WorkerComparisonPerformanceTest: 50,000 requests with 1,
  5, 10 and 20 workers, the same settings as the full benchmark.
- For a larger run, add `"-Dbenchmark.requests=100000"` (about twice
  as long).
- Fails if any run loses money, leaves a negative balance or a
  PROCESSING row, answers a request more or less than once, or if
  20 workers are not faster than 1.
- Writes the measured figures to target/performance-results/.
- Needs BANKING_BENCHMARK_DB_PASSWORD; resets banking_benchmark_db.
  Plain `mvn test` does not include it.

### Presentation UI

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=ui"
```

Then open http://127.0.0.1:8090 in a browser. Stop the application
with Ctrl+C.

- Needs BANKING_BENCHMARK_DB_PASSWORD. The UI uses
  banking_benchmark_db only.
- On first use, open Simulation and run one: it creates 1,000
  accounts and processes a seeded workload.
- Simulation runs 50,000 requests with 1, 5, 10 and 20 worker threads
  (about 2.5 minutes) and shows TPS, speedup and the correctness
  checks of every run. Fewer requests or worker counts can be chosen
  for a quicker demonstration.
- Simulation accepts 50,000 or more requests per run, up to 2,00,000
  (quick buttons for 50,000, 1,00,000 and 2,00,000).
- Tabs: Dashboard, New Transaction, Concurrency Demo, Simulation,
  Accounts, Transactions, Admin.
- New Transaction: deposit, withdrawal, transfer and UPI payment (a
  transfer through the UPI channel, at most ₹1,00,000). Before
  sending, the browser checks the input format and then the accounts:
  they exist and are not inactive; for a debit, the account is not
  frozen, the customer's KYC is verified and the balance is enough.
  The server checks everything again on the locked rows. Tick "Skip
  browser checks" to see the server reject or fail the request
  instead. The result lists each gate and links to the trace.
- Admin (branch manager view):
  - Reports: six reports, each filterable by transaction type,
    customer ID and account number, with "Query plan"
    (EXPLAIN ANALYZE) and "Export CSV". The same filters work with
    psql:
    `-v filter_type=TRANSFER -v filter_customer=440 -v filter_account=BMK000100`.
  - Transaction trace: the lifecycle of one transaction, its database
    rows and its log lines, from the UI request to the commit.
  - Account controls: freeze or activate an account, set a
    customer's KYC to pending or verified.
- The UI writes its log to logs/banking-ui.log.
- If port 8090 is in use, add `--server.port=8095` to the arguments:
  `"-Dspring-boot.run.arguments=--server.port=8095"`.

![Simulation: 50,000 requests with 1, 5, 10 and 20 workers](docs/screenshots/simulation.png)

![Concurrency demo](docs/screenshots/concurrency-demo.png)

![New Transaction: UPI payment with every validation gate](docs/screenshots/new-transaction.png)

![Admin: transaction trace from the UI request to the database](docs/screenshots/admin-trace.png)

### Quick demonstration (under a minute, including startup)

Processes 300 simulated requests with 4 workers on the benchmark
database. It shows every outcome type in the log:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark" "-Dspring-boot.run.arguments=--benchmark.run=true --benchmark.requests=300 --benchmark.workers=4 --benchmark.warmup-requests=0 --benchmark.accounts=20 --benchmark.inactive-accounts=2 --benchmark.initial-balance=3000.00 --benchmark.output-dir=target/demo --logging.level.com.banking.transaction.service=INFO"
```

### Full benchmark (about 3 minutes)

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark" "-Dspring-boot.run.arguments=--benchmark.run=true"
```

- 50,000 requests, with 1, 5, 10 and 20 workers.
- The same seed and the same starting state are used for every run.
- The Markdown report is written to benchmark-results/. Settings are
  in src/main/resources/application-benchmark.properties.

### SQL reports

```powershell
$env:PGPASSWORD = $env:BANKING_BENCHMARK_DB_PASSWORD
& $psql -h localhost -U banking_benchmark_user -d banking_benchmark_db -v customer_id=440 -v min_transactions=85 -f database/reports.sql
# The same queries as execution plans:
& $psql -h localhost -U banking_benchmark_user -d banking_benchmark_db -v customer_id=440 -v min_transactions=85 -v "explain_prefix=EXPLAIN (ANALYZE, BUFFERS)" -f database/reports.sql
Remove-Item Env:PGPASSWORD
```

Customer IDs depend on the latest benchmark reset. Find one with:

    SELECT MIN(customer_id) FROM customers;

### Development profile

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Connects to banking_db and logs the database identity.

## Development Environment

- Operating System: Windows 11
- Java: Eclipse Temurin 21.0.13.1 LTS
- Maven: 3.10.2
- PostgreSQL: 17.12
- Git: 2.54.0.windows.1
- Database Management Tool: pgAdmin 4

## Developer

Sahil Bhatt

## Disclaimer

This application is an educational technical assignment.
It uses synthetic customer data and simulated financial
transactions and is not intended for real-world banking use.
