
# Requirements Checklist and Traceability Matrix

## 1. Purpose

This document tracks all mandatory requirements of the
Newgen Multi-Threaded Banking Transaction Processing
System assignment.

A requirement must not be marked as VERIFIED or COMPLETED
without appropriate implementation and execution evidence.

## 2. Status Definitions

- NOT_STARTED: Implementation has not begun.
- IN_PROGRESS: Implementation is ongoing.
- IMPLEMENTED: Implementation exists but verification is pending.
- VERIFIED: Required verification has succeeded.
- COMPLETED: Implementation, verification, and documentation are complete.
- BLOCKED: An unresolved issue prevents progress.

## 3. Functional Requirements

Reference: Official Assignment PDF, Page 2, Section 3.

| ID | Requirement | Implementation Location | Verification | Evidence | Status |
|---|---|---|---|---|---|
| FR-01 | Maintain customer information | TBD | Database integration test | Pending | NOT_STARTED |
| FR-02 | Maintain accounts, balances and account status | TBD | Database integration test | Pending | NOT_STARTED |
| FR-03 | Deposit transactions | TBD | Deposit tests | Pending | NOT_STARTED |
| FR-04 | Withdrawal transactions | TBD | Withdrawal tests | Pending | NOT_STARTED |
| FR-05 | Account-to-account transfers | TBD | Transfer tests | Pending | NOT_STARTED |
| FR-06 | Reject invalid accounts | TBD | Invalid account test | Pending | NOT_STARTED |
| FR-07 | Reject invalid amounts | TBD | Validation tests | Pending | NOT_STARTED |
| FR-08 | Reject inactive accounts | TBD | Inactive account test | Pending | NOT_STARTED |
| FR-09 | Reject insufficient balance transactions | TBD | Insufficient balance test | Pending | NOT_STARTED |
| FR-10 | Prevent duplicate financial processing | TBD | Idempotency tests | Pending | NOT_STARTED |
| FR-11 | Maintain transaction history | TBD | Database verification | Pending | NOT_STARTED |
| FR-12 | Record successful, failed and rejected outcomes with traceable reasons | TBD | Audit integration tests | Pending | NOT_STARTED |

## 4. Technical Requirements

Reference: Official Assignment PDF, Pages 2-4,
Sections 6, 8 and 9.

| ID | Requirement | Implementation Location | Verification | Evidence | Status |
|---|---|---|---|---|---|
| TR-01 | Java 17 or higher | Environment | java -version | Temurin 21.0.13.1 | VERIFIED |
| TR-02 | Maven or Gradle | Environment / pom.xml | Maven version and project build | Maven 3.10.2 verified; build pending | IN_PROGRESS |
| TR-03 | PostgreSQL or MySQL | PostgreSQL | Database connection and application integration | PostgreSQL 17.12 verified; integration pending | IN_PROGRESS |
| TR-04 | JDBC or Spring Data JPA | TBD | Repository integration tests | Pending | NOT_STARTED |
| TR-05 | Bounded worker thread pool | TBD | Executor configuration and tests | Pending | NOT_STARTED |
| TR-06 | Safe concurrent account operations | TBD | Concurrency integration tests | Pending | NOT_STARTED |
| TR-07 | Explicit database transaction boundaries | TBD | Transaction and rollback tests | Pending | NOT_STARTED |
| TR-08 | Safe database locking strategy | TBD | Locking integration tests | Pending | NOT_STARTED |
| TR-09 | Deterministic transfer lock ordering | TBD | Concurrent transfer tests | Pending | NOT_STARTED |
| TR-10 | Application-level duplicate detection | TBD | Duplicate transaction tests | Pending | NOT_STARTED |
| TR-11 | Database uniqueness constraint | TBD | Constraint and duplicate tests | Pending | NOT_STARTED |
| TR-12 | SLF4J with Logback or Log4j2 | TBD | Logging verification | Pending | NOT_STARTED |
| TR-13 | Structured transaction logging | TBD | Actual sample logs | Pending | NOT_STARTED |
| TR-14 | Custom exceptions and error handling | TBD | Exception and validation tests | Pending | NOT_STARTED |
| TR-15 | JUnit 5 automated testing | TBD | Maven test execution | Pending | NOT_STARTED |
| TR-16 | Minimum 50,000 simulated transactions | TBD | Benchmark execution | Pending | NOT_STARTED |
| TR-17 | Benchmark with 1, 5, 10 and 20 workers | TBD | Four comparable benchmark runs | Pending | NOT_STARTED |

## 5. SQL Requirements

Reference: Official Assignment PDF, Page 3, Section 7.

| ID | Requirement | Implementation Location | Verification | Evidence | Status |
|---|---|---|---|---|---|
| SQL-01 | Normalized relational database schema | database/schema.sql (planned) | Schema review | Pending | NOT_STARTED |
| SQL-02 | Primary and foreign keys | database/schema.sql (planned) | Constraint verification | Pending | NOT_STARTED |
| SQL-03 | CHECK and UNIQUE constraints | database/schema.sql (planned) | Constraint tests | Pending | NOT_STARTED |
| SQL-04 | Appropriate indexes with justification | database/schema.sql (planned) | Index and query plan analysis | Pending | NOT_STARTED |
| SQL-05 | Joins, aggregates, grouping, filtering and transactional SQL | TBD | SQL execution | Pending | NOT_STARTED |
| SQL-06 | Top 10 accounts by transaction volume | database/reports.sql (planned) | Actual report execution | Pending | NOT_STARTED |
| SQL-07 | Failed transactions grouped by reason | database/reports.sql (planned) | Actual report execution | Pending | NOT_STARTED |
| SQL-08 | Daily transaction amount by transaction type | database/reports.sql (planned) | Actual report execution | Pending | NOT_STARTED |
| SQL-09 | Accounts with more than N transactions | database/reports.sql (planned) | Actual report execution | Pending | NOT_STARTED |
| SQL-10 | Complete transaction history for a customer | database/reports.sql (planned) | Actual report execution | Pending | NOT_STARTED |
| SQL-11 | Analyze at least three important queries using EXPLAIN or EXPLAIN ANALYZE | TBD | Actual execution plans | Pending | NOT_STARTED |

## 6. Mandatory Concurrency Scenario

Reference: Official Assignment PDF, Page 3, Section 6.1.

Initial account balance: INR 10,000.

Concurrent requests:

- Thread A: Withdrawal of INR 7,000.
- Thread B: Withdrawal of INR 5,000.

Expected results under normal processing:

- Exactly one successful withdrawal.
- Exactly one rejected withdrawal.
- Final balance of INR 3,000 or INR 5,000.
- No negative balance.
- Both outcomes remain traceable.

Verification method:

Repeatable JUnit integration test using PostgreSQL.

Status: NOT_STARTED

Actual evidence: Pending.

## 7. Mandatory Performance Testing

Reference: Official Assignment PDF, Page 3, Section 8.

| Workers | Minimum Transactions | Execution Time | Successful | Failed | Rejected | TPS | Status |
|---|---|---|---|---|---|---|---|
| 1 | 50,000 | Pending | Pending | Pending | Pending | Pending | NOT_STARTED |
| 5 | 50,000 | Pending | Pending | Pending | Pending | Pending | NOT_STARTED |
| 10 | 50,000 | Pending | Pending | Pending | Pending | Pending | NOT_STARTED |
| 20 | 50,000 | Pending | Pending | Pending | Pending | Pending | NOT_STARTED |

Additional required analysis:

- Database bottlenecks.
- Connection pool limitations.
- Lock contention.
- Throughput comparison.
- Reasons for diminishing performance improvements.
- Financial correctness after each benchmark.

All measurements must come from actual execution.

## 8. Mandatory Deliverables

Reference: Official Assignment PDF, Page 4, Section 10.

| ID | Deliverable | Evidence / Location | Status |
|---|---|---|---|
| D-01 | Complete version-controlled source code | Local Git repository initialized | IN_PROGRESS |
| D-02 | README with setup and execution instructions | README.md created | IN_PROGRESS |
| D-03 | Database DDL | Pending | NOT_STARTED |
| D-04 | Synthetic seed data | Pending | NOT_STARTED |
| D-05 | Reporting SQL | Pending | NOT_STARTED |
| D-06 | Architecture diagram | Pending | NOT_STARTED |
| D-07 | ER diagram | Pending | NOT_STARTED |
| D-08 | Unit and concurrency integration tests | Pending | NOT_STARTED |
| D-09 | Genuine structured sample logs | Pending | NOT_STARTED |
| D-10 | Actual performance test results | Pending | NOT_STARTED |
| D-11 | Performance analysis | Pending | NOT_STARTED |
| D-12 | Technical design note | Pending | NOT_STARTED |

## 9. Official Acceptance Criteria

Reference: Official Assignment PDF, Page 5, Section 13.

| ID | Acceptance Criterion | Status |
|---|---|---|
| AC-01 | No balance corruption under concurrent execution | NOT_STARTED |
| AC-02 | No successful withdrawal creates a negative balance | NOT_STARTED |
| AC-03 | Duplicate transaction IDs cause no duplicate financial impact | NOT_STARTED |
| AC-04 | Failures have consistent statuses, reasons and traceable logs | NOT_STARTED |
| AC-05 | Project can be configured and demonstrated using the README | NOT_STARTED |

## 10. Optional Enhancements

| Feature | Status |
|---|---|
| Spring Boot REST API | DEFERRED |
| Frontend dashboard | DEFERRED |
| Docker / Docker Compose | DEFERRED |
| Testcontainers | DEFERRED |
| Swagger / OpenAPI | DEFERRED |
| Micrometer metrics | DEFERRED |

Optional features must not delay mandatory requirements.

A dedicated local PostgreSQL test database will be used
instead of Testcontainers.

## 11. Evaluation Criteria

| Evaluation Area | Weight |
|---|---|
| Java design and code quality | 20% |
| Concurrency and thread safety | 20% |
| SQL and database design | 20% |
| Transaction and data integrity | 15% |
| Logging and exception handling | 10% |
| Automated testing | 10% |
| Documentation | 5% |
| Total | 100% |

## 12. Verification Policy

- Never fabricate test results, logs or performance metrics.
- Record actual implementation paths as files are created.
- Record actual evidence after successful verification.
- Keep unresolved requirements visible.
- Complete all mandatory requirements before final submission.
- Review this checklist after each significant development milestone.

## 13. Last Updated

Date: 2026-12-03

Phase: 06 - Repository Initialization

Current status: Initial requirement tracking established.
Application implementation and testing are pending.
---

## Phase 07 - Database Requirements Checkpoint

### Completed and Verified

- [x] PostgreSQL database environment configured.
- [x] Normalized relational database schema created.
- [x] Customers table implemented.
- [x] Accounts table implemented.
- [x] Transactions table implemented.
- [x] Transaction audit table implemented.
- [x] Failed transactions table implemented.
- [x] Primary key constraints implemented.
- [x] Foreign key constraints implemented and verified.
- [x] Unique constraints implemented and verified.
- [x] CHECK constraints implemented.
- [x] Database indexes implemented.
- [x] NUMERIC(19,2) used for monetary values.
- [x] Negative account balance prevention verified.
- [x] Duplicate transaction ID prevention verified at database level.
- [x] Sample customers and accounts created.
- [x] Development database connectivity verified.
- [x] Separate testing database configured.
- [x] Testing database connectivity verified.
- [x] Database access isolation verified.
- [x] Database schema SQL file created.
- [x] Seed data SQL file created.
- [x] Database ER diagram created.

### Partially Completed

- Database permissions script saved; execution verification pending.
- Idempotency: database uniqueness constraint implemented;
  application-level handling pending.
- Transaction auditing: database table implemented;
  Java audit functionality pending.
- Failure tracking: database table implemented;
  Java failure handling pending.
- Financial correctness: database balance constraint implemented;
  transaction and concurrency correctness pending.

### Pending Requirements

- [ ] Java database connectivity.
- [ ] Deposit transaction processing.
- [ ] Withdrawal transaction processing.
- [ ] Transfer transaction processing.
- [ ] Transaction commit and rollback handling.
- [ ] Database row-level locking.
- [ ] Deterministic account locking order.
- [ ] Application-level idempotency.
- [ ] Multi-threaded transaction processing.
- [ ] Thread pool management.
- [ ] Structured logging.
- [ ] Exception handling.
- [ ] JUnit integration testing.
- [ ] Concurrent withdrawal correctness testing.
- [ ] SQL analytical reports.
- [ ] SQL query execution plan analysis.
- [ ] Simulation of at least 50,000 transactions per benchmark run.
- [ ] Performance benchmarking.
- [ ] Final project documentation.
- [ ] Final assignment compliance verification.

### Important Note

Database-level implementation does not imply that the
corresponding Java application functionality is complete.
A requirement is fully completed only after implementation
and successful verification.
---

## Phase 08 - Java Foundation Requirements Checkpoint

### Completed and Verified

- [x] Java 21 LTS development environment.
- [x] Maven project configuration.
- [x] Spring Boot 3.5.16 configuration.
- [x] Required dependencies resolved.
- [x] Layered Java package structure created.
- [x] PostgreSQL JDBC driver configured.
- [x] Spring JdbcTemplate configured.
- [x] HikariCP connection pooling configured.
- [x] Development database connectivity verified.
- [x] Testing database connectivity verified.
- [x] Environment-specific Spring profiles configured.
- [x] Database credentials managed through environment variables.
- [x] JUnit 5 testing framework configured.
- [x] Three foundation integration tests passed.
- [x] Executable JAR successfully generated.
- [x] Standalone JAR execution verified.
- [x] Database permissions script verified in both environments.

### Partially Completed

- Logging: SLF4J and Logback available.
  Structured transaction logging remains pending.

- Testing: JUnit framework and three foundation tests verified.
  Banking business logic and concurrency tests remain pending.

- Transaction management: Spring JDBC infrastructure available.
  Actual transaction boundaries and rollback handling remain pending.

- Layered architecture: Package directories created.
  Data models, repositories and services remain pending.

### Mandatory Requirements Still Pending

- [ ] Java banking data models.
- [ ] Repository layer implementation.
- [ ] Deposit processing.
- [ ] Withdrawal processing.
- [ ] Fund transfer processing.
- [ ] Transaction commit and rollback.
- [ ] Pessimistic row-level locking.
- [ ] Deterministic transfer locking order.
- [ ] Application-level idempotency.
- [ ] Custom exception handling.
- [ ] Bounded thread pool.
- [ ] Multi-threaded transaction processing.
- [ ] Structured transaction logging.
- [ ] Financial correctness testing.
- [ ] Concurrency integration testing.
- [ ] SQL analytical reports.
- [ ] EXPLAIN ANALYZE verification.
- [ ] Simulation of at least 50,000 transactions per benchmark run.
- [ ] Performance comparison with 1, 5, 10 and 20 worker threads.
- [ ] Final documentation and assignment compliance audit.

### Verification Evidence

- Foundation tests executed: 3
- Tests passed: 3
- Failures: 0
- Errors: 0
- Skipped: 0
- Maven package: BUILD SUCCESS
- Executable JAR runtime: Verified

Foundation test success does not establish banking
transaction correctness or concurrency safety.
---

## Phase 09 - Data Models and Repository Requirements Checkpoint

### Completed and Verified

- [x] Five Java enums implemented.
- [x] Customer data model implemented.
- [x] Account data model implemented.
- [x] Transaction data model implemented.
- [x] Transaction audit data model implemented.
- [x] Failed transaction data model implemented.
- [x] TransactionRequest DTO implemented.
- [x] TransactionResult DTO implemented.
- [x] BigDecimal used for monetary values.
- [x] Immutable Java data models implemented.
- [x] Five read-only repository classes implemented.
- [x] Spring JdbcTemplate database operations verified.
- [x] Database-to-Java mapping using RowMapper verified.
- [x] Parameterized SQL queries implemented.
- [x] Nullable account ID mapping verified.
- [x] Account balance precision verified.
- [x] Transaction history retrieval verified.
- [x] Transaction status filtering verified.
- [x] Audit record retrieval verified.
- [x] Failure category filtering verified.
- [x] Automatic test data rollback verified.
- [x] Development database baseline counts and total
      balance remain unchanged.
- [x] Complete regression test suite passed.

### Partially Completed Requirements

- Repository layer:
  Read operations implemented and verified.
  Write operations and row-level locking pending.

- Financial correctness:
  BigDecimal mapping and database constraints verified.
  Actual banking operations and concurrency safety pending.

- Idempotency:
  Database uniqueness constraint and transaction ID
  lookup implemented.
  Atomic duplicate prevention pending.

- Audit and failure tracking:
  Data models, database tables and read operations verified.
  Actual audit and failure recording pending.

- Testing:
  Application foundation and repository tests passed.
  Business logic and concurrency testing pending.

### Mandatory Requirements Still Pending

- [ ] Transaction request validation.
- [ ] Custom banking exceptions.
- [ ] Deposit transaction processing.
- [ ] Withdrawal transaction processing.
- [ ] Fund transfer processing.
- [ ] Database transaction commit and rollback.
- [ ] Pessimistic row-level locking.
- [ ] Deterministic account locking order.
- [ ] Application-level idempotency.
- [ ] Bounded thread pool.
- [ ] Multi-threaded transaction processing.
- [ ] Structured transaction logging.
- [ ] Financial correctness testing.
- [ ] Concurrent withdrawal correctness testing.
- [ ] Deadlock prevention testing.
- [ ] Five mandatory SQL analytical reports.
- [ ] EXPLAIN ANALYZE verification for at least three queries.
- [ ] Simulation of at least 50,000 transactions per run.
- [ ] Performance benchmarking with 1, 5, 10 and 20 workers.
- [ ] Final project documentation.
- [ ] Final assignment compliance audit.

### Verified Test Evidence

- Test classes: 6
- Total tests executed: 32
- Tests passed: 32
- Failures: 0
- Errors: 0
- Skipped: 0
- Pass rate: 100%
- Regression build duration: 5.514 seconds
- Maven result: BUILD SUCCESS

### Important Note

Successful repository retrieval tests do not establish
financial transaction correctness, atomicity or concurrency
safety. These requirements must be independently implemented
and verified during the upcoming phases.
---

## Phase 10 - Takeover Checkpoint Progress (2026-12-04)

### Implemented and Verified (Uncommitted at Checkpoint)

- [x] Request validation (TransactionRequestValidator), including
      NUL-character rejection - 51 unit tests.
- [x] Custom exception hierarchy with error categories.
- [x] Repository write operations with MANDATORY transaction
      propagation - 17 integration tests.
- [x] Pessimistic row lock query (findByIdForUpdate) - repository
      level only.

### Still Pending

- [ ] Transaction service layer (deposit, withdrawal, transfer).
- [ ] Explicit TransactionTemplate boundaries and rollback.
- [ ] Deterministic ascending account ID lock ordering.
- [ ] Atomic idempotent transaction ID claim and replay policy.
- [ ] Failure and audit persistence outside rolled-back work.
- [ ] Concurrent withdrawal test (10000 / 7000 / 5000).
- [ ] Bounded ThreadPoolExecutor and simulator.
- [ ] SQL reports, EXPLAIN ANALYZE, benchmarks, final docs.

### Verified Test Evidence

- Total tests: 100, Passed: 100, Failures: 0, Errors: 0
- Maven result: BUILD SUCCESS
- Test database tables empty after testing: Verified

---

## Phase 10 - Progress Update (2026-12-04, after CORE-04.3)

- [x] Idempotent transaction ID claim (CORE-04.1).
- [x] Deposit processing with row locking (CORE-04.2).
- [x] Withdrawal processing with insufficient balance protection
      (CORE-04.3).
- [x] Inactive account protection for deposits and withdrawals.
- [x] Explicit TransactionTemplate boundaries and rollback.
- [x] Failure and audit persistence after rollback.
- [x] Mandatory concurrent withdrawal test (10000 / 7000 / 5000),
      repeated 20 times, with a lock mutation check.
- [ ] Transfer processing with ascending account ID lock order.
- [ ] Rejection persistence for invalid requests (CORE-04.5).
- [ ] Bounded ThreadPoolExecutor and simulator.
- [ ] SQL reports, EXPLAIN ANALYZE, benchmarks, final docs.

Verified regression: 161 tests passed, 0 failures.

---

## Phase 10 - Progress Update (2026-12-04, after CORE-04.4)

- [x] Transfer processing with ascending account ID lock order.
- [x] Transfer atomicity, including rollback after a partial write.
- [x] Deadlock prevention test (opposing concurrent transfers).
- [x] Balance conservation under concurrent transfers.
- [ ] Rejection persistence for invalid requests (CORE-04.5).
- [ ] Bounded ThreadPoolExecutor and simulator.
- [ ] SQL reports, EXPLAIN ANALYZE, benchmarks, final docs.

Verified regression: 178 tests passed, 0 failures.

---

## Phase 10 - Progress Update (2026-12-04, after CORE-04.5)

- [x] Invalid transaction rejection with persisted REJECTED records.
- [x] Request entry point (processRequest).
- [x] Hostile input handling (NUL, CR/LF, oversized values).
- [x] CORE-04 Transaction Service Layer complete.
- [ ] Bounded ThreadPoolExecutor with backpressure (CORE-05).
- [ ] Transaction simulator, 50,000+ requests per run.
- [ ] Benchmarks with 1, 5, 10 and 20 workers.
- [ ] Five SQL reports and EXPLAIN ANALYZE for at least 3 queries.
- [ ] README, DESIGN_NOTE.md, architecture diagram, sample logs.

Verified regression: 186 tests passed, 0 failures.

---

## Phase 13 - Final Traceability (2026-12-04)

This section supersedes the status columns of the original tables
above. Those tables are kept unchanged for history. Every VERIFIED
item has execution evidence:
- tests: mvn test, final regression (count recorded in
  DEVELOPMENT_PROGRESS.md, Phase 13);
- or measured output in benchmark-results/.

### Functional Requirements

| ID | Status | Evidence |
|---|---|---|
| FR-01 Customers | VERIFIED | schema.sql; CustomerRepositoryTest |
| FR-02 Accounts, balances, status | VERIFIED | schema.sql (CHECK balance >= 0, status); AccountRepositoryTest, AccountRepositoryWriteTest |
| FR-03 Deposit | VERIFIED | DepositProcessingTest |
| FR-04 Withdrawal | VERIFIED | WithdrawalProcessingTest |
| FR-05 Transfer | VERIFIED | TransferProcessingTest, TransferAtomicityTest |
| FR-06 Reject invalid accounts | VERIFIED | INVALID_ACCOUNT (REJECTED) and ACCOUNT_NOT_FOUND (FAILED): TransactionRequestValidatorTest, processing tests |
| FR-07 Reject invalid amounts | VERIFIED | TransactionRequestValidatorTest, RejectionProcessingTest |
| FR-08 Reject inactive accounts | VERIFIED | ACCOUNT_INACTIVE in deposit, withdrawal and transfer tests |
| FR-09 Reject insufficient balance | VERIFIED | WithdrawalProcessingTest, TransferProcessingTest |
| FR-10 Prevent duplicate processing | VERIFIED | TransactionClaimServiceTest; concurrent duplicate tests; 983 duplicates per benchmark run with money conserved |
| FR-11 Transaction history | VERIFIED | transactions table; Report 5 (ReportQueriesIntegrationTest) |
| FR-12 Outcomes with traceable reasons | VERIFIED | failed_transactions and transaction_audit rows for every FAILED and REJECTED outcome; RejectionProcessingTest |

### Technical Requirements

| ID | Status | Evidence |
|---|---|---|
| TR-01 Java 17+ | VERIFIED | Java 21 |
| TR-02 Maven | VERIFIED | mvn test, BUILD SUCCESS |
| TR-03 PostgreSQL | VERIFIED | PostgreSQL 17.12 |
| TR-04 JDBC | VERIFIED | Spring JdbcTemplate repositories |
| TR-05 Bounded worker pool | VERIFIED | TransactionExecutor; TransactionExecutorTest |
| TR-06 Safe concurrent account operations | VERIFIED | Mandatory scenario 20/20; concurrent deposit, withdrawal and transfer tests; mutation checks (DESIGN_NOTE.md, section 3) |
| TR-07 Explicit transaction boundaries | VERIFIED | TransactionTemplate T1, T2, T3 (DESIGN_NOTE.md, section 2); TransferAtomicityTest |
| TR-08 Locking strategy | VERIFIED | SELECT FOR UPDATE; prevention of lost updates, dirty outcomes and negative balances documented in DESIGN_NOTE.md, section 3 |
| TR-09 Deterministic transfer lock order | VERIFIED | Ascending account_id; opposite-direction transfer test; the source-first mutation caused deadlocks |
| TR-10 Application-level duplicate detection | VERIFIED | TransactionClaimService |
| TR-11 Database uniqueness constraint | VERIFIED | uq_transaction_id |
| TR-12 SLF4J with Logback | VERIFIED | All logging through SLF4J |
| TR-13 Structured transaction logging | VERIFIED | key=value fields; TransactionLoggingIntegrationTest; samples/logs/ |
| TR-14 Custom exceptions | VERIFIED | exception package: InsufficientBalanceException, AccountNotFoundException, DuplicateTransactionException, InvalidTransactionException and others |
| TR-15 JUnit 5 | VERIFIED | Full regression |
| TR-16 At least 50,000 transactions | VERIFIED | 50,000 per run (benchmark-20261204-222437.md) |
| TR-17 1, 5, 10 and 20 workers | VERIFIED | Same report; PERFORMANCE_ANALYSIS.md |

### SQL Requirements

| ID | Status | Evidence |
|---|---|---|
| SQL-01 to SQL-03 | VERIFIED | schema.sql was applied to all three databases, and every test runs against it. UNIQUE (transaction_id) is exercised by the idempotency tests. No dedicated test deliberately violates each CHECK constraint. |
| SQL-04 Indexes with justification | VERIFIED | DESIGN_NOTE.md, section 6; index use seen in EXPLAIN output |
| SQL-05 Joins, aggregates, grouping, filtering, transactional SQL | VERIFIED | reports.sql; repositories (ON CONFLICT, FOR UPDATE) |
| SQL-06 to SQL-10 Reports | VERIFIED | reports.sql; ReportQueriesIntegrationTest; reports-20261204.txt |
| SQL-11 EXPLAIN analysis of at least 3 queries | VERIFIED | All 5 analyzed: explain-20261204.txt; PERFORMANCE_ANALYSIS.md, section 9 |

### Deliverables (assignment section 10)

| ID | Status | Location |
|---|---|---|
| D-01 Source code in version control | COMPLETED | Git repository |
| D-02 README with setup, assumptions and run instructions | COMPLETED | README.md; the demo command was executed as written |
| D-03 DDL | COMPLETED | database/schema.sql |
| D-04 Seed data | COMPLETED | database/seed.sql |
| D-05 Reporting SQL | COMPLETED | database/reports.sql |
| D-06 Architecture diagram | COMPLETED | docs/ARCHITECTURE_DIAGRAM.md (Mermaid) |
| D-07 ER diagram | COMPLETED | docs/ER_DIAGRAM.png |
| D-08 Unit and concurrency integration tests | COMPLETED | src/test |
| D-09 Genuine structured sample logs | COMPLETED | samples/logs/ |
| D-10 Performance results | COMPLETED | benchmark-results/ |
| D-11 Performance analysis | COMPLETED | docs/PERFORMANCE_ANALYSIS.md |
| D-12 Design note | COMPLETED | docs/DESIGN_NOTE.md |

### Acceptance Criteria (assignment section 13)

| ID | Status | Evidence |
|---|---|---|
| AC-01 No balance corruption under concurrency | VERIFIED | Concurrency tests; money conserved in all 4 benchmark runs |
| AC-02 No negative balance | VERIFIED | Mandatory scenario; 0 negative balances in every run; CHECK constraint |
| AC-03 No duplicate financial impact | VERIFIED | Idempotency tests; benchmark duplicates |
| AC-04 Consistent failure status, reason and logs | VERIFIED | ADR-018 mapping; failure and audit rows; TransactionLoggingIntegrationTest |
| AC-05 Setup and demonstration from the README | VERIFIED | Commands taken from the README and executed on 2026-12-04 |

### Known Limitations

- RISK-007 (accepted, documented in DESIGN_NOTE.md, section 8).
- RISK-005 (open, low).

---

## Phase 15 - Traceability Update (2026-12-04)

- RISK-005 is RESOLVED (completion timestamps use clock_timestamp(),
  verified by CompletionTimestampTest).
- The remaining known limitation is RISK-007, accepted and documented.
- Regression: 233 tests, 0 failures, 0 skipped.

---

## Phase 17 - Presentation UI Traceability (2026-12-05)

The assignment does not require a UI. This was added for the
presentation (ADR-024).

| Item | Evidence |
|---|---|
| Transactions from a form use the same service layer | UiIntegrationTest: manual withdrawal and replay |
| Mandatory concurrency scenario shown live | Concurrency Demo tab; UiIntegrationTest, 5 runs |
| Simulation with correctness checks | Simulation tab; BenchmarkRunner.runOnce |
| Five mandatory reports | Reports tab; SQL from database/reports.sql |
| Development and test data untouched | ui profile uses banking_benchmark_db only |
| No internal details in error responses | ApiControllerTest.shouldHideInternalErrorDetails |

Test total: 247 tests, 0 failures, 0 skipped.

### Phase 17.1 Update (2026-12-05)

| Item | Evidence |
|---|---|
| PERF: 50,000 requests at 1, 5, 10 and 20 workers, from the UI | Simulation tab; DEVELOPMENT_PROGRESS.md, Phase 17.1 |
| Correctness after every run | Money conserved, 0 negative balances, 0 PROCESSING, 0 errors in all four runs |

Test total: 250 tests, 0 failures, 0 skipped.

## Phase 18 - Reviewer Feedback Traceability (2026-12-05)

| Feedback item | Evidence |
|---|---|
| UI to submit deposit, withdrawal and transfer | New Transaction tab (Phase 17) |
| Frontend validation | app.js validateTransaction; checked in headless Edge (DEVELOPMENT_PROGRESS.md, Phase 18) |
| Backend validation | TransactionRequestValidator and its tests (unchanged); "Skip browser checks" shows a server REJECTED |
| Admin section with the five reports | Reports tab |
| Report filter: transaction type | ReportQueriesIntegrationTest.topAccountsShouldFilterByTypeCustomerAndAccount, failuresShouldFilterByTypeCustomerAndAccount, thresholdShouldFilterByTypeAndCustomer, customerHistoryShouldFilterByTypeAndAccount |
| Report filter: customer | Same tests, and dailyAmountsShouldFilterByAccountAndCustomer |
| Report filter: account number | Same tests |
| Filter input validated | ReportQueriesTest.shouldRejectUnknownReportAndInvalidParameters, shouldBindFilters |
| UI work does not weaken transaction correctness | UI calls the same service layer; full suite passes; Concurrency Demo exactly-one-success test |
| 1/5/10/20 comparison as an automated test | WorkerComparisonPerformanceTest; `mvn test -Pperformance` passed (PERFORMANCE_ANALYSIS.md, section 12) |
| Exception for a frozen account | AccountInactiveException (ACCOUNT_INACTIVE); KYC not modelled, not required |

Test total: 256 tests in `mvn test`, 0 failures, 0 skipped. Plus 1
performance test with `mvn test -Pperformance`, passed.

## Phase 19 - Reviewer Walkthrough Traceability (2026-12-05)

Each point of the reviewer's walkthrough, with what already existed
and what Phase 19 added.

| Walkthrough point | Status | Evidence |
|---|---|---|
| Deposits, withdrawals, transfers | Existed | DepositProcessingTest, WithdrawalProcessingTest, TransferProcessingTest |
| UPI payments | Added | TRANSFER with channel UPI, limit 1,00,000.00 (ADR-027); AccountRulesIntegrationTest UPI tests; TransactionRequestValidatorTest UPI tests; New Transaction "UPI payment" |
| Request validation: account exists, amount valid, account active, balance sufficient | Existed on the server; added in the browser | Server: TransactionRequestValidator, then the checks on the locked row. Browser: validateTransaction (format) and checkAccounts (exists, active, frozen, KYC, balance), checked in headless Edge (DEVELOPMENT_PROGRESS.md, Phase 19) |
| SUCCESS, FAILED and REJECTED outcomes, each audited | Existed | RejectionProcessingTest; audit rows asserted in the processing tests; Transaction trace shows them |
| No duplicate transactions (idempotency) | Existed | INSERT ... ON CONFLICT DO NOTHING claim; TransactionClaimServiceTest; DepositProcessingTest.shouldReplaySuccessfulDuplicateWithoutSecondCredit; TransferProcessingTest.shouldTransferOnceForRepeatedId |
| Locking and rollback | Existed | Pessimistic SELECT ... FOR UPDATE in ascending account ID order; TransferProcessingTest.shouldNotDeadlockOnOpposingConcurrentTransfers; TransferAtomicityTest.shouldRollBackDebitWhenCreditFails |
| 10,000 balance, 7,000 and 5,000 at the same time, no negative balance | Existed | WithdrawalProcessingTest.mandatoryScenarioExactlyOneConcurrentWithdrawalSucceeds; Concurrency Demo tab |
| Custom exceptions: insufficient balance, account not found | Existed | InsufficientBalanceException, AccountNotFoundException |
| Custom exceptions: account frozen, KYC pending | Added | AccountFrozenException, KycPendingException; AccountRulesIntegrationTest (11 tests); UiIntegrationTest.adminControlsShouldTriggerFrozenAndKycExceptions |
| Duplicate handling | Existed | Handled by the idempotency claim, not by an exception (ADR-027) |
| Structured logging from UI initiation to database save | Added | UI_TRANSACTION_RECEIVED, TRANSACTION_CLAIM, TRANSACTION_COMPLETED, UI_TRANSACTION_RESPONSE (ADR-028); UiIntegrationTest.traceShouldFollowUiTransactionFromRequestToDatabaseAndLog; TransactionTraceTest |
| SQL: schema, indexes, normalization | Existed | database/schema.sql, migration 001, DESIGN_NOTE.md |
| SQL: EXPLAIN ANALYZE | Existed in psql; added in the UI | PERFORMANCE_ANALYSIS.md sections 9 and 10; Admin "Query plan" button (ReportQueries.explain) |
| SQL: joins, aggregations, grouping | Existed; extended | Reports 1 to 5; Report 6 with GROUPING SETS (ReportQueriesIntegrationTest.amountSummaryShouldGroupByAccountAndTypeWithSubtotals) |
| Admin section for a branch manager, 5 to 6 reports | Added | Admin tab (ADR-029): six reports, filters, query plan, CSV export, transaction trace, account controls |
| Report: top accounts by transactions | Existed | Report 1 |
| Report: failed transactions | Existed | Report 2 |
| Report: amount by type, by customer, by account number | Existed in part; added | Report 3 (by day and type); Report 6 (by customer, account and type, with subtotals) |
| 50,000+ transactions | Extended | UI accepts up to 2,00,000 per run; `mvn test -Pperformance -Dbenchmark.requests=100000` (PERFORMANCE_ANALYSIS.md, section 13) |
| Automated performance test at 1, 5, 10, 20 threads | Existed | WorkerComparisonPerformanceTest (ADR-026) |

Not done, by decision: login and roles for the admin panel (UI-005);
an optimistic-locking variant (the project uses pessimistic locking,
see DESIGN_NOTE.md).

Test total: 281 tests in `mvn test`, 0 failures, 0 skipped. Plus 1
performance test with `mvn test -Pperformance`, passed with 100,000
requests per run.

Update: the Admin "Query plan" button was removed (ADR-029 addendum).
The SQL EXPLAIN ANALYZE row is covered by psql and
PERFORMANCE_ANALYSIS.md sections 9 and 10.
Test total after this change: 280 tests in `mvn test`, 0 failures, 0 skipped.
Unknown API URLs now answer 404 (DEVELOPMENT_PROGRESS.md, Phase 19).
Test total: 281 tests in `mvn test`, 0 failures, 0 skipped.
