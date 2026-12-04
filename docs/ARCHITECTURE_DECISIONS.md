
# Architecture Decisions

## 1. Purpose

This document records the important architectural and
engineering decisions for the Multi-Threaded Banking
Transaction Processing System.

Each decision includes the selected approach, alternatives,
justification, trade-offs, and implementation implications.

All decisions are approved design choices unless otherwise
specified. Implementation and verification remain pending
until the relevant development phases are completed.

---

## ADR-001: Java 21 LTS

### Problem

Select a reliable Java version that satisfies the official
assignment requirements.

### Alternatives

- Java 17 LTS
- Java 21 LTS

### Decision

Use Eclipse Temurin Java 21 LTS.

### Rationale

- Meets the mandatory Java 17+ requirement.
- Provides modern Java language features.
- Supports concurrency and enterprise application development.
- Long-term support release.

### Trade-offs

The development and execution environments must provide
a compatible Java version.

### Status

ACCEPTED - Environment verified.

---

## ADR-002: Layered Modular Monolith

### Problem

Select an architecture that is maintainable, understandable,
and suitable for the assignment scope.

### Alternatives

- Unstructured monolithic application
- Layered modular monolith
- Microservices architecture

### Decision

Use a layered modular monolith.

### Rationale

- Clear separation of responsibilities.
- Simplified development and debugging.
- Easier transaction management.
- Easier automated testing.
- Reduced infrastructure complexity.

### Trade-offs

Application components are deployed together rather than
independently.

### Implementation Implications

Maintain separate packages for domain models, repositories,
services, concurrency, configuration, and simulation.

### Status

ACCEPTED - Implementation pending.

---

## ADR-003: Spring Boot

### Problem

Simplify Java application configuration and component
management.

### Alternatives

- Plain Java
- Spring Framework
- Spring Boot

### Decision

Use a compatible stable Spring Boot release.

### Rationale

- Simplifies application configuration.
- Provides dependency injection.
- Supports JDBC and transaction management.
- Integrates with logging and testing libraries.

### Trade-offs

Introduces framework dependencies and requires understanding
of Spring application configuration.

The exact compatible version will be finalized during
application foundation setup.

### Status

ACCEPTED - Version selection pending.

---

## ADR-004: PostgreSQL

### Problem

Select a relational database for reliable financial data
storage and concurrent transactions.

### Alternatives

- MySQL
- PostgreSQL

### Decision

Use PostgreSQL 17.12 for local development.

### Rationale

- Strong relational database capabilities.
- Supports ACID transactions.
- Supports row-level locking.
- Supports exact numeric data types.
- Provides database constraints and query analysis tools.

### Trade-offs

Requires database installation, configuration, and
connection management.

### Status

ACCEPTED - Database environment verified.

---

## ADR-005: Spring JDBC Instead of JPA

### Problem

Select a database access strategy that provides explicit
control over banking SQL operations.

### Alternatives

- Plain JDBC
- Spring JDBC with JdbcTemplate
- Spring Data JPA

### Decision

Use Spring JDBC and JdbcTemplate.

### Rationale

- Direct control over SQL queries.
- Explicit account-locking operations.
- Predictable database interactions.
- Reduced JDBC boilerplate.
- Demonstrates SQL proficiency.

### Trade-offs

Requires manual SQL queries and database-to-object mapping.

### Status

ACCEPTED - Implementation pending.

---

## ADR-006: Exact Monetary Arithmetic

### Problem

Prevent floating-point precision errors in financial
calculations.

### Alternatives

- float
- double
- Integer minor units
- BigDecimal

### Decision

Use BigDecimal in Java and NUMERIC(19,2) in PostgreSQL.

### Rationale

- Supports exact decimal monetary calculations.
- Avoids binary floating-point precision errors.
- Maintains consistent monetary values between Java
  and PostgreSQL.

### Trade-offs

Requires explicit precision, scale, range validation,
and comparison handling.

### Implementation Implications

Reject unsupported monetary precision instead of silently
rounding transaction amounts.

### Status

ACCEPTED - Implementation pending.

---

## ADR-007: Explicit Database Transactions

### Problem

Ensure that financial operations remain atomic and
consistent.

### Alternatives

- Independent database updates
- Declarative transaction management
- Programmatic transaction management

### Decision

Use Spring TransactionTemplate for explicit transaction
boundaries.

### Rationale

- Makes transaction boundaries easier to understand.
- Supports controlled commit and rollback behaviour.
- Ensures transfer debit and credit operations are atomic.

### Trade-offs

Requires explicit coordination of transaction execution,
exception handling, and failure persistence.

### Status

ACCEPTED - Implementation pending.

---

## ADR-008: Pessimistic Row-Level Locking

### Problem

Prevent lost updates and incorrect balances when multiple
transactions operate on the same account.

### Alternatives

- Pessimistic locking
- Optimistic locking
- Atomic conditional SQL updates

### Decision

Use PostgreSQL SELECT FOR UPDATE within explicit database
transactions.

Use READ COMMITTED transaction isolation.

### Rationale

- Protects selected account rows from conflicting updates.
- Allows validation against the current locked account state.
- Provides straightforward financial correctness reasoning.
- Suitable for transfers involving multiple accounts.

### Trade-offs

- Contending transactions may wait for locks.
- High account contention may reduce throughput.
- Lock timeouts and deadlocks require appropriate handling.

### Status

ACCEPTED - Implementation pending.

---

## ADR-009: Deterministic Transfer Lock Ordering

### Problem

Reduce deadlock risk during simultaneous transfers between
the same accounts.

### Alternatives

- Lock source account first
- Lock destination account first
- Consistent internal account ID ordering

### Decision

Acquire account locks in ascending internal account ID order.

### Rationale

Consistent ordering reduces circular lock dependencies
between concurrent transfers.

### Trade-offs

Account identifiers must be resolved before acquiring
the required locks.

This strategy reduces deadlock risk but does not guarantee
the elimination of every possible database deadlock.

### Status

ACCEPTED - Implementation pending.

---

## ADR-010: Database-Backed Idempotency

### Problem

Prevent repeated transaction IDs from applying additional
financial changes.

### Alternatives

- Application-level duplicate checking only
- In-memory duplicate tracking
- Database uniqueness and application-level checking

### Decision

Use application-level duplicate detection together with
a database UNIQUE constraint and atomic transaction ID claim.

### Rationale

Database-enforced uniqueness protects against simultaneous
duplicate requests and does not depend on application memory.

### Planned Replay Policy

- Identical completed request: Return original outcome.
- Same ID with different request details: Reject conflict.
- Concurrent duplicates: At most one financial impact.
- Uncertain commit outcome: Reconcile before retrying.

### Trade-offs

Requires careful request comparison, database transaction
coordination, and failure recovery.

### Status

ACCEPTED - Implementation pending.

---

## ADR-011: Bounded Worker Thread Pool

### Problem

Process large workloads without uncontrolled thread creation
or unbounded task accumulation.

### Alternatives

- One thread per transaction
- Unbounded executor queue
- Fixed-size bounded ThreadPoolExecutor

### Decision

Use a configurable ThreadPoolExecutor with a bounded
task queue, Callable, and Future.

### Rationale

- Reuses worker threads.
- Controls resource consumption.
- Supports comparable benchmark configurations.
- Provides controlled concurrent execution.

### Trade-offs

Queue saturation requires an explicit backpressure strategy.

### Implementation Implications

Support benchmark worker counts of 1, 5, 10, and 20.

Never silently discard accepted transaction requests.

### Status

ACCEPTED - Implementation pending.

---

## ADR-012: HikariCP Connection Pooling

### Problem

Avoid creating a new physical database connection for
every financial transaction.

### Alternatives

- Direct database connections
- Database connection pooling

### Decision

Use HikariCP.

### Rationale

- Reuses database connections.
- Reduces connection creation overhead.
- Supports configurable connection limits.

### Trade-offs

Workers may wait when all connections are occupied.

Connection pool capacity and worker count must be
configured independently.

### Status

ACCEPTED - Implementation pending.

---

## ADR-013: Structured Logging and Persistent Auditing

### Problem

Maintain traceable transaction outcomes and diagnostic
information.

### Alternatives

- Console print statements
- Unstructured application logs
- Structured logging with persistent database auditing

### Decision

Use SLF4J with Logback and dedicated database audit
and failure tables.

### Rationale

- Supports investigation and troubleshooting.
- Provides meaningful transaction context.
- Preserves business outcomes in the database.
- Meets official logging requirements.

### Trade-offs

Additional logging and database writes may introduce
performance overhead.

### Status

ACCEPTED - Implementation pending.

---

## ADR-014: Local PostgreSQL Integration Testing

### Problem

Select an isolated environment for database integration
and concurrency testing.

### Alternatives

- Mock database only
- In-memory database
- Testcontainers
- Dedicated local PostgreSQL test database

### Decision

Use JUnit 5 with a dedicated local PostgreSQL database
named banking_test_db.

### Rationale

- Docker is currently unavailable.
- Uses the same database engine as development.
- Supports actual transaction and locking verification.
- Prevents test cleanup from modifying development data.

### Trade-offs

Requires dedicated database setup and controlled test-data
initialization.

### Status

ACCEPTED - Test database setup pending.

---

## ADR-015: External Configuration and Secret Protection

### Problem

Prevent database credentials and confidential configuration
from being exposed in source code.

### Alternatives

- Hardcoded credentials
- Committed configuration containing passwords
- External configuration and environment variables

### Decision

Use environment variables and external configuration.

### Rationale

- Keeps credentials outside source code.
- Supports multiple environments.
- Reduces accidental credential exposure.

### Trade-offs

Applications require correct environment configuration
before execution.

### Status

ACCEPTED - Initial .gitignore created.

---

## ADR-016: Deferred REST API and Frontend

### Problem

Balance optional demonstration features with mandatory
backend engineering requirements.

### Alternatives

- Build frontend first
- Develop backend and frontend simultaneously
- Complete and verify backend before optional enhancements

### Decision

Prioritize mandatory backend functionality.

Consider REST API and frontend development only after
mandatory correctness, testing, SQL, and performance
requirements are verified.

### Rationale

The official assignment prioritizes Java design,
concurrency, SQL, and financial data integrity.

### Trade-offs

A graphical interface will not be available during the
initial development phases.

### Status

ACCEPTED - Optional enhancements deferred.

---

## ADR-017: Reproducible Performance Benchmarking

### Problem

Compare different worker configurations fairly.

### Decision

Use the same reproducible workload, equivalent starting
database balances, consistent logging settings, and
controlled benchmark configuration.

Perform separate runs with 1, 5, 10, and 20 workers,
processing at least 50,000 requests per run.

### Rationale

Controlled conditions allow meaningful performance
comparison and bottleneck analysis.

### Trade-offs

Requires isolated benchmark data and careful result
collection.

Concurrent execution order may produce different business
rejection counts despite identical starting conditions.

### Status

ACCEPTED - Implementation pending.

---

## 2. Decision Review Policy

- Record new architectural decisions when required.
- Do not change approved decisions without justification.
- Document verified compatibility issues and alternatives.
- Update implementation and verification evidence as
  development progresses.
- Never claim that a planned design has been implemented
  without actual evidence.

## 3. Last Updated

Date: 2026-12-03

Phase: 06 - Repository Initialization

---

## Phase 07 - Database Architecture Decision Updates

### Decision: Normalized Relational Database

- Selected database: PostgreSQL 17.12
- Five related tables are used.
- Primary keys and foreign keys maintain data integrity.
- Customer, account, transaction, audit and failure data
  are stored separately.

Reason:
Reduce data duplication and maintain consistent relationships.

### Decision: Monetary Data Precision

- Database type: NUMERIC(19,2)
- Java type: BigDecimal
- Negative account balances are prohibited.
- Non-finite numeric values are prohibited.

Reason:
Avoid floating-point precision errors in financial calculations.

### Decision: Database-Level Idempotency

- External transaction IDs have a UNIQUE constraint.
- Internal transaction records use BIGINT identity keys.
- Application-level idempotency handling will be implemented later.

Reason:
Prevent duplicate processing of the same transaction request.

### Decision: Database Indexing

- Total indexes: 16
- Constraint-generated indexes: 8
- Explicitly created indexes: 8

Reason:
Improve lookup performance, transaction history retrieval
and analytical reporting.

Index effectiveness will be evaluated using EXPLAIN ANALYZE.

### Decision: Separate Development and Testing Environments

Development:
- Database: banking_db
- User: banking_user
- Contains sample customers and accounts.

Testing:
- Database: banking_test_db
- User: banking_test_user
- Initially empty.
- Test fixtures will be created programmatically.

Reason:
Protect development data and ensure repeatable testing.

### Decision: Least Privilege

- Application users are non-superusers.
- Development user has restricted table permissions.
- Test user has CRUD permissions for test fixture management.
- Cross-database connection permissions are denied.
- Database passwords must never be committed to Git.

Reason:
Reduce accidental data modification and unauthorized access.

### Decision: Database Setup Reproducibility

Database setup artifacts:

- database/schema.sql
- database/seed.sql
- database/permissions.sql
- docs/ER_DIAGRAM.png

Reason:
Make the database environment reproducible on another machine.

### Decision: Transaction Concurrency Strategy

Planned implementation:

- PostgreSQL READ COMMITTED isolation.
- Pessimistic row-level locking using SELECT FOR UPDATE.
- Deterministic ascending account ID locking for transfers.
- Explicit transaction commit and rollback.
- Success reported only after successful database commit.

Status:
Design finalized. Java implementation and concurrency
verification are pending.
---

## Phase 08 - Java Foundation Architecture Decisions

### Decision: Java and Spring Boot

- Java version: 21 LTS
- Spring Boot version: 3.5.16
- Build tool: Maven
- Packaging: Executable JAR

Reason:
Simplify application configuration, dependency management,
testing and deployment.

### Decision: Spring JDBC

- Use JdbcTemplate for database operations.
- Use explicit SQL queries.
- Avoid ORM-based abstraction for core transaction processing.

Reason:
Maintain direct control over SQL queries, database locking
and financial transaction behaviour.

### Decision: HikariCP Connection Pooling

- Maximum pool size: 20
- Minimum idle connections: 2
- Connection timeout: 30000 ms
- Idle timeout: 600000 ms
- Maximum lifetime: 1800000 ms

Reason:
Reuse database connections and control resource consumption
during concurrent transaction processing.

These initial settings will be evaluated during benchmarking.

### Decision: Environment-Specific Spring Profiles

- Development profile: dev
- Testing profile: test
- Common configuration: application.properties

Reason:
Use the same application code with isolated database
environments and separate credentials.

### Decision: Environment-Based Credentials

- BANKING_DB_PASSWORD
- BANKING_TEST_DB_PASSWORD

Reason:
Prevent database passwords from being hardcoded
or committed to version control.

### Decision: Constructor Dependency Injection

Use constructor injection for application dependencies.

Reason:
Make dependencies explicit and improve code maintainability
and testability.

### Decision: Database Connectivity Verification

Use DatabaseConnectionChecker with CommandLineRunner
and JdbcTemplate.

Reason:
Verify actual PostgreSQL connectivity during startup
and fail startup when database connectivity fails.

### Decision: Standalone Backend Application

- Web application type: none
- Automatic SQL initialization: disabled
- REST API and frontend: deferred

Reason:
Prioritize mandatory transaction processing, concurrency,
financial correctness and performance requirements.

### Decision: Real Database Integration Testing

- Testing framework: JUnit 5
- Test database: banking_test_db
- Test profile: test
- Foundation tests: 3 passed

Reason:
Verify application behaviour against real PostgreSQL
instead of relying exclusively on mocked database operations.

### Decision: Executable JAR Distribution

Use Spring Boot Maven Plugin to package the application
with its runtime dependencies.

Reason:
Allow the packaged application to run independently
without requiring Maven or an IDE.

Status:
Executable JAR generation and runtime verified.
---

## Phase 09 - Data Model and Repository Architecture Decisions

### Decision: Immutable Data Models

- Use private final fields.
- Use constructor-based initialization.
- Provide getter methods without setters.

Reason:
Reduce accidental object modification and shared mutable
state in multi-threaded execution.

Immutable models alone do not guarantee database
transaction correctness.

### Decision: Type-Safe Enums

Implemented enums:
- AccountStatus
- TransactionType
- TransactionStatus
- TransactionChannel
- ErrorCategory

Reason:
Represent valid application states using standardized
constants and reduce invalid value handling errors.

### Decision: Monetary Precision

- Java monetary type: BigDecimal
- PostgreSQL monetary type: NUMERIC(19,2)

Reason:
Prevent floating-point precision errors during
financial calculations.

Repository monetary precision mapping has been verified.

### Decision: Date and Time Representation

Use OffsetDateTime for PostgreSQL TIMESTAMPTZ columns.

Reason:
Represent timestamps with UTC offset information
and support reliable transaction auditing.

### Decision: Separate Request, Persistence and Result Models

- TransactionRequest represents incoming raw data.
- Transaction represents persisted database records.
- TransactionResult represents the processing outcome.

Reason:
Separate request validation, database persistence
and transaction processing responsibilities.

### Decision: Preserve Raw Transaction Input

Incoming transaction fields are represented using String.
Validated monetary amounts use BigDecimal.

Reason:
Allow invalid requests to be identified and their
rejection reasons to be recorded.

### Decision: Explicit Database Mapping

Use Spring JdbcTemplate with dedicated RowMapper objects.

Reason:
Maintain direct control over SQL execution and
database-to-Java object conversion.

### Decision: Parameterized SQL Queries

Use SQL placeholders and bind parameters through JdbcTemplate.

Reason:
Prevent SQL injection through input values and avoid
unsafe SQL string concatenation.

### Decision: Optional-Based Single Record Retrieval

Repository methods return Optional for records that
may not exist.

Reason:
Represent missing records explicitly and reduce
unexpected null reference errors.

### Decision: Separate Read and Transactional Write Operations

Read-only repositories are implemented and verified.

Upcoming operations:
- Transactional account balance updates.
- Pessimistic row-level locking.
- Transaction record insertion and status updates.
- Audit and failure record insertion.

Reason:
Keep database access separate from business logic
and transaction management responsibilities.

### Decision: Real PostgreSQL Repository Testing

- Use the test Spring profile.
- Use banking_test_db and banking_test_user.
- Verify database identity before inserting test fixtures.
- Use @Transactional for automatic test rollback.

Reason:
Verify actual SQL execution, PostgreSQL data types,
constraints and database mapping.

### Verification Evidence

- Java source files compiled: 19
- Repository classes: 5
- Test classes: 6
- Automated tests passed: 32/32
- Failures: 0
- Errors: 0
- Automatic test rollback: Verified
- Development database baseline: Unchanged

### Important Limitation

Repository retrieval correctness has been verified.

Financial transaction atomicity, application-level
idempotency and concurrency safety require separate
implementation and verification.
---

## Phase 10 - Transaction Processing Decisions

### ADR-018: Transaction Status and Error Category Mapping

Status: ACCEPTED - Confirmed by the developer on 2026-12-04.

| Scenario | Status | Error category |
|---|---|---|
| Invalid transaction ID | REJECTED | INVALID_TRANSACTION_ID |
| Invalid transaction type | REJECTED | INVALID_TRANSACTION_TYPE |
| Invalid or non-positive amount | REJECTED | INVALID_AMOUNT |
| Invalid channel | REJECTED | INVALID_CHANNEL |
| Missing or malformed account number | REJECTED | INVALID_ACCOUNT |
| Same-account transfer | REJECTED | SAME_ACCOUNT_TRANSFER |
| Account not found | FAILED | ACCOUNT_NOT_FOUND |
| Inactive account | FAILED | ACCOUNT_INACTIVE |
| Insufficient balance | FAILED | INSUFFICIENT_BALANCE |
| Maximum balance exceeded | FAILED | BALANCE_LIMIT_EXCEEDED |
| Database error, rollback confirmed | FAILED | DATABASE_ERROR |
| Successfully committed transaction | SUCCESS | None |

Definitions:

- REJECTED: The request is invalid at the input validation
  stage. No account is locked or read for balance purposes.
- FAILED: The request is valid, but it cannot complete because
  of business rules or execution conditions. Any partial work
  is rolled back, so there is no financial impact.
- SUCCESS: Returned only after a confirmed database commit.

INVALID_ACCOUNT is not in the original developer table. It follows
the same rule because the validator raises it at the input stage.

Rationale:

- This preserves the classification used in earlier development.
- The official assignment and candidate briefing define the
  SUCCESS, FAILED and REJECTED statuses but do not map specific
  scenarios to them. Checked on 2026-12-04.
- Business failures such as insufficient balance appear in the
  mandatory report "Failed transactions grouped by reason".

Superseded guidance:

- PROJECT_CONTEXT.md section 11 and the master guide (section 2.2)
  describe FAILED as technical-only. For this project, ADR-018
  takes precedence.

Duplicate transaction IDs (confirmed on 2026-12-04, CORE-04.1):

| Duplicate scenario | Returned to caller | Original row |
|---|---|---|
| Same ID, different details | REJECTED / DUPLICATE_TRANSACTION | Unchanged |
| Same ID and details, original PROCESSING | REJECTED / DUPLICATE_TRANSACTION (in progress) | Unchanged |
| Same ID and details, original final | Original status replayed, duplicate flag set | Unchanged |

A duplicate never creates a new row and never has financial impact.

### ADR-019: Two-Phase Persistence for Idempotency and Failures

Status: PROPOSED

1. Claim the transaction ID atomically in a short committed
   transaction (INSERT ... ON CONFLICT DO NOTHING).
2. Perform the financial work in a TransactionTemplate:
   lock accounts in ascending account_id order, validate,
   update balances, set SUCCESS, write audit, then commit.
3. On a business rejection or technical failure, roll back the
   financial work. Then record REJECTED or FAILED with audit
   and failure rows in a separate transaction.

Reason: Failure records survive rollbacks, and duplicate
requests never abort the financial transaction.

---

## Phase 10 - Implementation Status Updates (2026-12-04)

| ADR | Status |
|---|---|
| ADR-007 Explicit transactions | IMPLEMENTED - TransactionTemplate, REQUIRES_NEW, READ COMMITTED |
| ADR-008 Pessimistic locking | IMPLEMENTED - Lock mutation checks fail without FOR UPDATE |
| ADR-009 Lock ordering | IMPLEMENTED - Source-first mutation produced PostgreSQL deadlocks; ascending order produced none |
| ADR-010 Idempotency | IMPLEMENTED for validated requests (CORE-04.1) |
| ADR-018 Status mapping | ACCEPTED and enforced by service tests |
| ADR-019 Two-phase persistence | IMPLEMENTED - Failure rows survive rollback |

No deadlock retry is implemented. With consistent lock ordering,
transfers between the same pair of accounts cannot form a lock cycle.
Any unexpected database error is recorded as FAILED / DATABASE_ERROR
after a confirmed rollback.

---

## ADR-020: Rejected Requests Do Not Claim Their Transaction ID

Status: ACCEPTED - Implemented in CORE-04.5 on 2026-12-04.
Open to developer review.

### Problem

A request that fails input validation must be recorded as REJECTED
(ADR-018). If its row stored the transaction ID:

- A later valid request with the same ID would be treated as a
  duplicate and could never be processed.
- An invalid request reusing an already committed ID would violate
  the UNIQUE constraint, and the rejection could not be recorded.

### Decision

- Rejected rows are stored with transaction_id = NULL.
- The requested transaction ID is kept, sanitized, in
  failed_transactions.failure_reason for traceability.
- Only validated requests claim an ID (CORE-04.1).

This follows the idempotency-key practice of payment APIs such as
Stripe: no idempotent result is saved for requests that fail
parameter validation.

### Trade-offs

- A rejected row cannot be found by transaction_id directly. Use the
  failure reason text or the time window instead.
- A client that keeps sending the same invalid request creates one
  REJECTED row per attempt. This is intended, as each attempt is
  audited.

### Input Safety

- Raw fields are stored with NUL characters replaced and their
  length limited.
- The requested ID written to logs and failure reasons has all
  control characters (including CR and LF) replaced, which prevents
  log injection.

---

## ADR-021: Blocking Backpressure for the Bounded Executor

Status: ACCEPTED - Confirmed by the developer on 2026-12-04.

### Decision

TransactionExecutor uses blocking submit:

- A Semaphore with (workers + queueCapacity) permits is acquired
  before each submit and released when the task finishes.
- When all workers are busy and the logical queue is full, the
  submitter waits. No request is dropped, and memory stays bounded.

### Alternatives Rejected

- CallerRunsPolicy: the submitting thread would execute tasks itself.
  The real number of concurrent workers would then exceed the
  configured count, which distorts the 1/5/10/20 worker comparison.
- AbortPolicy or DiscardPolicy: these drop accepted work. That is
  forbidden by ADR-011.

### Implementation Detail - Permit Release Window

- A task releases its permit just before its worker polls the next
  queued task. If the physical queue held exactly queueCapacity
  tasks, a new submit could hit a full queue in that window and be
  rejected.
- The physical ArrayBlockingQueue therefore has queueCapacity +
  workers slots. The semaphore still bounds the total number of
  outstanding tasks.
- Evidence: with the slack removed, the rapid-submission test failed
  3/3 times with RejectedExecutionException. With the slack, it
  passes.

## ADR-022: Dedicated Benchmark Database

Status: ACCEPTED - Confirmed by the developer on 2026-12-04.
Database creation by the developer is pending.

- Database: banking_benchmark_db
- User: banking_benchmark_user (non-superuser)
- Password variable: BANKING_BENCHMARK_DB_PASSWORD
- Spring profile: benchmark (application-benchmark.properties)
- Permissions: database/permissions.sql, benchmark branch. Includes
  TRUNCATE for fast reset between runs. CONNECT is revoked from
  PUBLIC.

Reason: 50,000+ requests x 4 worker configurations must not touch
development data (ADR-017), and must not share a database with the
automated tests.

---

## ADR-023: Masked Account Identifiers in Logs

Date: 2026-12-04

Status: Accepted

### Context

Assignment section 6.4 requires each log line to include the
"relevant account identifier", and also says to avoid "full sensitive
account data".

A review against section 6.4 found three gaps:
- SUCCESS lines had no account field.
- FAILED lines printed the exception message. For example, the
  InsufficientBalanceException message contains the full account
  number and the available balance.
- The DEBUG level was not used.

### Decision

- LogMasking.maskAccount keeps only the last four characters
  (****0276), strips control characters, and prints "-" when the
  value is absent.
- Every completion and duplicate line contains these fields:
  - transactionId, type;
  - sourceAccount and destinationAccount (masked);
  - channel, amount, status, errorCategory, durationMs.
- FAILED lines no longer include the reason text. The full reason is
  still stored in failed_transactions.reason for investigation.
- REJECTED lines keep the reason, because validation messages never
  contain account numbers or balances.
- DEBUG: event=ACCOUNT_LOCKED with accountId (internal ID, not the
  account number) and the lock wait time.

### Consequences

- Log lines can be correlated with an account without exposing it.
- The full detail stays in access-controlled database tables.
- Investigating a FAILED outcome needs a database lookup by
  transactionId. The log line still gives the category.
- Verified by TransactionLoggingIntegrationTest:
  - It captures the real log output.
  - It asserts that the full account number and the balance never
    appear.
  - Mutation check: putting the reason back into the FAILED log made
    the test fail.

---

## ADR-024: Local Presentation UI

Date: 2026-12-05

Status: ACCEPTED - Requested by the developer, because reviewers
prefer a UI for the presentation. ADR-016 deferred a frontend until
the mandatory requirements were verified; that was completed in
Phase 16.

### Problem

The system is a console application. Its behaviour (concurrency,
idempotency, failures, throughput, reports) is visible only through
logs, test output and SQL. A presentation needs a visual way to
start transactions and show the outcome.

### Decision

- One new dependency: spring-boot-starter-web. No template engine,
  no JavaScript framework, no CDN. The page is plain HTML, CSS and
  JavaScript in src/main/resources/static, so it also works offline.
- The web server starts only in the new ui profile. Every other
  profile keeps spring.main.web-application-type=none, and all web
  classes are annotated @Profile("ui").
- The ui profile group also activates the benchmark profile, so the
  UI runs on banking_benchmark_db. banking_db and banking_test_db are
  never used by the UI.
- The UI is a thin layer. Every transaction goes through
  TransactionProcessingService::processRequest, with the same
  validation, idempotency, locking and audit as the tests and the
  benchmark. The simulation reuses BenchmarkRunner.runOnce and its
  correctness checks.
- The reports run the SQL from database/reports.sql, so psql, the
  integration test and the UI share one copy of each query. User
  input is validated and bound as a parameter, never concatenated.
- Operations that change data (simulation, concurrency demo, manual
  transaction) share one lock. A second request while one runs gets
  HTTP 409. This keeps the simulation's money-conservation check
  valid.
- Security for local use:
  - The server listens on 127.0.0.1 only; there is no login.
  - Error responses contain a short message only; stack traces and
    SQL stay in the server log.
  - Money is sent as an exact decimal string, never as a JSON number.
  - The page inserts data with textContent only, never as HTML.
- Default port 8090, because 8080 is often used by other local
  servers.

### Alternatives

- Thymeleaf server-side pages: a second dependency and a template
  language, for no benefit here.
- A React or Angular frontend: a Node.js build and many dependencies.
- A separate demo database: more setup for reviewers. The benchmark
  database is already isolated and resettable.

### Consequences

- The presentation shows the mandatory concurrency scenario, the
  simulation with correctness checks, and the five reports.
- Opening the UI does not change data. A simulation resets
  banking_benchmark_db, after a confirmation in the browser.
- Not suitable for deployment as it is: no authentication, no HTTPS,
  local only. Accepted for an educational presentation (UI-001).

### ADR-024 Addendum (2026-12-05): Background Simulation

- A simulation of 50,000 requests with 1, 5, 10 and 20 workers takes
  about 2.5 minutes. It runs on a single background thread and the
  browser polls its progress, instead of holding one HTTP request
  open for minutes.
- At most one simulation runs at a time. It holds the shared operation
  permit until it ends, so no other change can disturb its
  money-conservation check.
- Only the latest simulation is kept, in memory. Its results are not
  written to a file; the benchmark command still writes the Markdown
  report.

---

## ADR-025: Report Filters and Two-Layer Input Validation

**Date:** 2026-12-05
**Status:** Accepted

### Context

Reviewer feedback for the presentation asked for:

- validation on both the frontend and the backend for deposit,
  withdrawal and transfer;
- an admin view of the five mandatory reports with filters such as
  transaction type, customer and account number.

### Decision

Report filters:

- database/reports.sql gains three optional psql variables:
  filter_type, filter_customer and filter_account. Empty means no
  filter, so every existing psql command and test result is
  unchanged.
- The UI reads the same file, so psql and the UI still run identical
  SQL. ReportQueries validates each filter before binding it:
  - transaction_type must be DEPOSIT, WITHDRAWAL or TRANSFER;
  - customer_id must be a positive number;
  - account_number must be at most 30 characters, without control
    characters.
- All values are bound as parameters; none is concatenated into SQL.
- How each report applies a filter:
  - Reports 1 and 4 (per-account rankings) filter the ranked
    accounts; the type filter limits which transactions are counted.
  - Reports 2 and 3 filter transactions by their requested account
    numbers. These are stored for every SUCCESS and FAILED row, and
    for REJECTED rows that had an account number.
  - Report 5 already selects one customer. The account filter narrows
    it to one of the customer's accounts, so DEBIT and CREDIT are
    relative to that account.
- customer_history now requires a customer ID in the UI API. Before,
  a missing ID silently returned an empty result.

Input validation:

- The browser checks required fields, length limits, the amount
  format (positive, at most two decimal places, within the supported
  limit) and that a transfer uses two different accounts. Messages
  appear next to the field; nothing is sent until they are fixed.
- The amount limit is compared as a decimal string, never as a
  floating-point number.
- The server (TransactionRequestValidator) still validates every
  request. The browser checks only improve feedback; they are not
  trusted.
- A "Skip browser checks" option sends the input unchanged, so the
  server-side REJECTED outcome can be shown in a presentation.

### Consequences

- Business rules exist in two places for input format. The server
  copy is authoritative; a divergence can only make the browser
  stricter or looser, never let invalid data in.
- The browser checks have no automated tests (see UI-003 in
  KNOWN_ISSUES.md). They were checked manually in a browser.
- Business conditions that need the database (unknown, inactive or
  frozen account, insufficient balance) are reported by the server
  only. AccountInactiveException covers a frozen account. KYC status
  is not modelled; it was an example in the feedback, not a
  requirement.

---

## ADR-026: Worker Comparison as an Automated Test

**Date:** 2026-12-05
**Status:** Accepted

### Context

The 1/5/10/20-worker comparison could be run through the benchmark
command or the UI. Reviewer feedback asked for it to be runnable as a
repeatable automated command or test.

### Decision

- WorkerComparisonPerformanceTest runs the benchmark session with the
  settings in application-benchmark.properties: 50,000 seeded
  requests, 1, 5, 10 and 20 workers, each run from the same reset
  starting state.
- It is a JUnit test tagged "performance". The default `mvn test`
  excludes the tag (it takes about three minutes); the Maven profile
  `performance` runs only that tag:

      mvn test -Pperformance

- Assertions for every run:
  - money conserved, no negative balance, no PROCESSING row;
  - every one of the 50,000 requests answered exactly once
    (SUCCESS + FAILED + REJECTED = requests), no execution error;
  - the same number of duplicate requests and the same starting
    total as the first run, so the workload is identical.
- Throughput depends on the machine, so the only performance
  assertion is that the last (largest) worker count is faster than
  the first. Exact TPS values are written to a Markdown report in
  target/performance-results/, in the same format as the benchmark
  command's report.
- Like the other benchmark tests, it runs only when
  BANKING_BENCHMARK_DB_PASSWORD is set and resets
  banking_benchmark_db by design.
- BenchmarkCommand.environment() became a package-level static method
  so that the test and the command describe the environment the same
  way.

### Consequences

- A reviewer can repeat the comparison with one command and get a
  pass or fail result plus the measured figures.
- No fixed TPS threshold is asserted, so the test does not fail on a
  slower machine. A real slowdown is visible in the report, not in
  the test result.

## ADR-027: Frozen Accounts, Pending KYC and UPI Payments

**Date:** 2026-12-05
**Status:** Accepted

### Context

The reviewer's walkthrough named custom exceptions for a frozen
account and for pending KYC, and listed UPI payments next to
deposits, withdrawals and transfers. The schema had only ACTIVE and
INACTIVE accounts and four channels.

### Decision

- Migration 002 (database/migrations/002_frozen_kyc_upi.sql, also in
  schema.sql) adds:
  - account status FROZEN;
  - customers.kyc_status, VERIFIED or PENDING, default VERIFIED, so
    every existing customer stays verified;
  - channel UPI in the successful-transaction check.
- Account rules, checked on the locked row inside the transaction:

  | State | Debit (withdrawal, transfer source) | Credit (deposit, transfer destination) |
  |---|---|---|
  | INACTIVE | FAILED, ACCOUNT_INACTIVE | FAILED, ACCOUNT_INACTIVE |
  | FROZEN | FAILED, ACCOUNT_FROZEN | allowed |
  | KYC PENDING | FAILED, KYC_PENDING | allowed |

  A frozen account can still receive money, as with a debit freeze in
  a bank. On a debit the checks run in the order inactive, frozen,
  KYC, balance, so one reason is reported.
- New exceptions AccountFrozenException and KycPendingException
  extend the existing BankingException hierarchy, so the service maps
  them to FAILED, with a failure row and an audit row, like the other
  business failures.
- The KYC status is read in the same locking query as the account
  (SELECT ... FROM accounts JOIN customers ... FOR UPDATE OF a). Only
  the account row is locked; a KYC change is an administrative change,
  not part of a transaction.
- UPI is a channel, not a transaction type: a UPI payment is a
  TRANSFER with channel UPI. The validator rejects (REJECTED) a UPI
  deposit or withdrawal (INVALID_CHANNEL) and a UPI amount above
  100,000.00 (UPI_LIMIT_EXCEEDED). The limit is a project setting in
  MonetaryConstants, not a regulatory claim.
- The simulator keeps its explicit list of the four original
  channels, so the seeded workload, and therefore every benchmark
  figure, stays comparable with earlier runs.

### Consequences

- The business exceptions thrown during processing are now:
  insufficient balance, account not found, account inactive, account
  frozen, KYC pending and balance limit exceeded. A duplicate request
  is not detected by an exception: the idempotency claim
  (INSERT ... ON CONFLICT DO NOTHING) finds the existing row and the
  stored outcome is returned (DuplicateTransactionException exists
  in the exception package but is not thrown).
- Existing databases need migration 002, run once as postgres.
- One more join in the locking query; the measured benchmark figures
  are in PERFORMANCE_ANALYSIS.md, section 13.

## ADR-028: Tracking a UI Transaction from Request to Database

**Date:** 2026-12-05
**Status:** Accepted

### Context

The reviewer asked for structured logging that follows every
transaction from the moment it is started in the UI until it is
saved in the database. In the ui profile the service log level was
ERROR, because the benchmark profile (part of the ui group) silences
it for speed.

### Decision

- UiOperations logs event=UI_TRANSACTION_RECEIVED before calling the
  service and event=UI_TRANSACTION_RESPONSE after it, with a request
  ID (UIREQ-xxxxxxxx), the transaction ID and masked account numbers.
- For a manual transaction and the concurrency demo, the service
  logger is raised to INFO through Spring's LoggingSystem and restored
  afterwards. These operations run one at a time (the UI operation
  permit), so the change cannot leak into a simulation. Simulations
  keep ERROR, so their throughput is unchanged.
- Together with the existing service events, one manual transaction
  produces: UI_TRANSACTION_RECEIVED, TRANSACTION_CLAIM,
  TRANSACTION_COMPLETED (or a failure event), UI_TRANSACTION_RESPONSE.
- The ui profile writes the log to logs/banking-ui.log (ignored by
  Git).
- Admin > Transaction trace (GET /api/admin/trace) shows, for one
  transaction ID: the transactions row, its audit and failure rows,
  the current state of the accounts, and every log line containing
  that transaction ID, read from the last 8 MB of the log file.
- Administrative changes (account status, KYC) are logged as
  ADMIN_ACCOUNT_STATUS_CHANGED and ADMIN_KYC_STATUS_CHANGED.

### Consequences

- The lifecycle of a transaction can be shown on screen during a
  presentation, with the database rows and log lines side by side.
- A REJECTED request is stored without its transaction ID (ADR-020),
  so the trace finds its log lines but no transaction row; the page
  says so.
- Only the UI log file is searched; it is local and not rotated.

## ADR-029: Admin Panel for a Branch Manager

**Date:** 2026-12-05
**Status:** Accepted

### Context

The reviewer described an admin or administrator section "from the
view of a branch manager" with five or six reports, such as top
accounts by transactions, failed transactions, and amounts by type,
by customer and by account number.

### Decision

- The Reports tab became the Admin tab, with three parts:
  - Reports: six report cards. Every report has the type, customer
    and account filters where they apply, a Query plan button (the
    same SQL with EXPLAIN (ANALYZE, BUFFERS)) and an Export CSV button
    (built in the browser from the rows already shown; values
    starting with = + - @ that are not numbers are prefixed with ' to
    prevent spreadsheet formula injection).
  - Transaction trace (ADR-028).
  - Account controls: look up an account; freeze, activate or mark
    it inactive; set the customer's KYC to pending or verified. These
    write only to banking_benchmark_db, guarded like the simulation.
- Report 6, amount_by_customer_account, is added to
  database/reports.sql. It uses GROUP BY GROUPING SETS to return, in
  one query, detail rows per customer, account and type, a subtotal
  per customer and a grand total. GROUPING() labels each row, so a
  real NULL is never confused with a total row.
- Report 6 counts account legs: a transfer appears once as a debit of
  the source account and once as a credit of the destination
  account. A transfer between two accounts of the same customer is
  therefore counted twice in that customer's total, and its debit and
  credit cancel out in the net amount.
- The old #reports link opens the Admin tab.

### Consequences

- The five mandatory reports are unchanged; Report 6 is extra.
- There is still no login (UI-001): the admin panel is for a local
  presentation only.

### ADR-029 Addendum (2026-12-05): Query Plan Button Removed

The "Query plan" button in Admin > Reports and its endpoint
(GET /api/reports/{name}/plan, ReportQueries.explain) were removed at
the developer's request: not needed for the presentation. EXPLAIN
(ANALYZE, BUFFERS) for every report remains available through psql
with -v "explain_prefix=EXPLAIN (ANALYZE, BUFFERS)", and the measured
plans remain in PERFORMANCE_ANALYSIS.md, sections 9 and 10.
