
# Project Context

## 1. Project Information

- Project: Multi-Threaded Banking Transaction Processing System
- Company: Newgen Software
- Developer: Sahil Bhatt
- Project Type: Technical Pre-Joining Assignment
- Suggested Duration: 15–20 Days
- Current Phase: Phase 06 - Repository Initialization

## 2. Project Objective

Develop a reliable Java-based banking transaction processing
system that ensures financial correctness, safe concurrent
execution, database consistency, idempotency, auditability,
and measurable performance.

The application will use synthetic customers, accounts,
and simulated banking transactions.

## 3. Official Requirements

- Customer and account management.
- Deposit, withdrawal, and account-to-account transfer.
- Invalid transaction rejection.
- Insufficient balance protection.
- Inactive account protection.
- Bounded thread pool.
- Safe concurrent transaction processing.
- Explicit database transaction boundaries.
- Deterministic account locking order.
- Duplicate transaction protection.
- Structured logging and custom exceptions.
- Persistent transaction history and audit records.
- JUnit 5 unit and integration testing.
- Five mandatory SQL reports.
- Query execution analysis for at least three queries.
- Minimum 50,000 simulated transactions per benchmark run.
- Performance comparison using 1, 5, 10, and 20 workers.
- Reproducible documentation and Git version control.

## 4. Development Environment

| Tool | Version / Status |
|---|---|
| Operating System | Windows 11 |
| Java | Eclipse Temurin 21.0.13.1 LTS |
| Java Compiler | Confirmed working |
| Maven | 3.10.2 |
| PostgreSQL | 17.12 |
| Git | 2.54.0.windows.1 |
| VS Code | Installed |
| Java Extension Pack | Installed |
| pgAdmin 4 | Database connection verified |
| Docker | Not installed; optional |

## 5. Selected Technology Stack

- Java 21 LTS
- Spring Boot
- Apache Maven
- PostgreSQL
- Spring JDBC / JdbcTemplate
- Spring TransactionTemplate
- HikariCP
- ThreadPoolExecutor
- Callable and Future
- SLF4J and Logback
- JUnit 5
- Git
- Visual Studio Code

Exact dependency versions will be finalized during
application foundation setup.

## 6. Project Identifiers

- Local project folder: banking-transaction-system2
- Maven Group ID: com.banking
- Maven Artifact ID: banking-transaction-system
- Java Base Package: com.banking.transaction
- Development Database: banking_db
- Test Database: banking_test_db

## 7. Selected Architecture

Layered Modular Monolith Architecture.

Transaction Input / Simulator
    -> Concurrent Execution Layer
    -> Transaction Service Layer
    -> Transaction Management
    -> Repository Layer
    -> HikariCP Connection Pool
    -> PostgreSQL Database

Logging, auditing, automated testing, and performance
measurement are cross-cutting concerns.

## 8. Planned Java Packages

- config
- domain
- dto
- exception
- repository
- service
- concurrency
- simulator
- reporting
- util
- controller (optional REST API)

Packages will be created incrementally when required.

## 9. Proposed Database Tables

- customers
- accounts
- transactions
- transaction_audit
- failed_transactions

The final database schema will be established during Phase 07.

## 10. Engineering Decisions

- Monetary calculations: Java BigDecimal.
- Database monetary type: NUMERIC(19,2).
- Locking: Pessimistic row-level locking.
- Locking mechanism: SELECT FOR UPDATE.
- Transaction isolation: READ COMMITTED.
- Transfer lock order: Ascending internal account ID.
- Transaction management: Spring TransactionTemplate.
- Idempotency: Application-level check and database
  uniqueness constraint.
- Concurrency: Fixed-size bounded ThreadPoolExecutor.
- Database access: Parameterized SQL queries.
- Configuration: External configuration and environment
  variables.
- Integration testing: Separate local PostgreSQL test
  database.
- Frontend and REST API: Optional, deferred until mandatory
  backend requirements are verified.

## 11. Transaction Status Definitions

### SUCCESS

The financial operation has completed and its database
transaction has successfully committed.

### REJECTED

The transaction violates a validation rule or banking
business rule.

### FAILED

A technical failure occurred and the absence of committed
financial impact has been confirmed.

Uncertain commit outcomes require reconciliation before
assigning a definitive result.

## 12. Financial Correctness Invariants

- Account balances must never become unintentionally negative.
- Successful transfers must conserve the combined balance.
- Failed transfers must not partially modify account balances.
- Duplicate transaction IDs must not create additional
  financial impact.
- Monetary calculations must not use float or double.
- SUCCESS must be returned only after confirmed database commit.
- Failure information must remain traceable.
- Database constraints must protect financial integrity.

## 13. Mandatory Concurrency Scenario

Initial account balance: INR 10,000.

- Thread A requests withdrawal of INR 7,000.
- Thread B requests withdrawal of INR 5,000.

Expected result:

- Exactly one withdrawal succeeds under normal processing.
- The other withdrawal is rejected.
- Final account balance is INR 3,000 or INR 5,000.
- Account balance never becomes negative.

This behaviour must be verified through repeatable automated
integration tests using PostgreSQL.

## 14. Development Protocol

- One small actionable step at a time.
- Verify each step before progressing.
- Resolve errors before starting new implementation.
- Preserve existing working functionality.
- Create Git checkpoints after verified milestones.
- Maintain persistent project documentation.
- Never fabricate test results or benchmark measurements.
- Protect credentials and confidential information.

## 15. Current Implementation Status

- Assignment requirements reviewed.
- Technical fundamentals understood.
- Technology stack and architecture selected.
- Development environment setup completed.
- Local Git repository initialized.
- Initial documentation creation in progress.

Database schema, Java application, business operations,
concurrency mechanisms, tests, and benchmarks have not yet
been implemented.

## 16. Source of Truth

1. Official Newgen Assignment PDF.
2. Official Newgen Candidate Briefing PDF.
3. AI Project Development Master Guide.
4. Confirmed project-specific engineering decisions.
5. Official technical documentation.

## 17. Disclaimer

This project is an educational technical assignment using
synthetic data. It is not intended for real-world banking
deployment.
