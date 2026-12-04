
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
---

## Phase 07 - Database Development Checkpoint

### Database Environment

- Database engine: PostgreSQL 17.12
- Database management tool: pgAdmin 4
- Host: localhost
- Port: 5432

### Database Configuration

| Environment | Database | Username |
|---|---|---|
| Development | banking_db | banking_user |
| Testing | banking_test_db | banking_test_user |

Database passwords must never be committed to Git.

### Database Tables

1. customers
2. accounts
3. transactions
4. transaction_audit
5. failed_transactions

### Database Design

- Relational database with normalized tables.
- Primary keys use BIGINT identity columns.
- Monetary values use NUMERIC(19,2).
- Negative account balances are prohibited.
- External transaction IDs have a uniqueness constraint.
- Foreign keys maintain referential integrity.
- Successful transactions must satisfy type-specific constraints.
- Explicit indexes support transaction processing and reporting.
- Timestamps use TIMESTAMPTZ.

### Verified Schema Information

- Total tables: 5
- Primary keys: 5
- Foreign keys: 5
- Unique constraints: 3
- CHECK entries: 36, including NOT NULL checks
- Total indexes: 16

### Development Seed Data

| Account Number | Balance | Status |
|---|---:|---|
| ACC1001 | 10000.00 | ACTIVE |
| ACC1002 | 5000.00 | ACTIVE |
| ACC1003 | 25000.00 | ACTIVE |
| ACC1004 | 0.00 | ACTIVE |
| ACC1005 | 15000.00 | INACTIVE |

- Total customers: 4
- Total accounts: 5
- Total initial balance: INR 55000.00
- Active accounts: 4
- Inactive accounts: 1
- Initial transactions: 0

### Database Security

- Separate development and testing users.
- Both application users are non-superusers.
- Development user has restricted table permissions.
- Development user cannot delete table records.
- Test user can insert, update and delete test records.
- Cross-database connection permissions are denied.
- Both database connections have been verified.

### Testing Database

- Uses the same schema as the development database.
- All five tables are initially empty.
- Automated tests will create their own test fixtures.
- Development seed data must not be inserted into the test database.
- Test cleanup must verify the target database before deleting records.

### Database Artifacts

- database/schema.sql
- database/seed.sql
- database/permissions.sql
- docs/ER_DIAGRAM.png

### Verification Completed

- Table creation verified.
- Constraints and indexes verified in development database.
- Negative balance prevention verified.
- Duplicate transaction ID prevention verified.
- Foreign key enforcement verified.
- Development seed data verified.
- Development and testing connectivity verified.
- Table permissions verified.
- Cross-database isolation verified.
- Empty test database verified.

### Remaining Work

- Reusable permissions script execution has not yet been tested.
- Complete persistent documentation updates.
- Commit database development artifacts to Git.
- Proceed to Phase 08: Java Project Foundation.
---

## Phase 08 - Java Project Foundation Checkpoint

### Finalized Technology Stack

- Java: Eclipse Temurin 21.0.13.1 LTS
- Maven: 3.10.2
- Spring Boot: 3.5.16
- Database: PostgreSQL 17.12
- Database access: Spring JDBC and JdbcTemplate
- Connection pooling: HikariCP
- Logging: SLF4J and Logback
- Testing: JUnit 5
- Packaging: Executable JAR

### Maven Project Identity

- Group ID: com.banking
- Artifact ID: banking-transaction-system
- Version: 1.0.0-SNAPSHOT
- Base package: com.banking.transaction
- Packaging: jar

### Application Package Structure

- config: Application configuration
- model: Banking data models
- repository: Database operations
- service: Banking business logic
- exception: Custom exceptions
- simulator: Transaction simulation
- util: Reusable utility functions

### Implemented Java Classes

- BankingTransactionApplication.java
- config/DatabaseConnectionChecker.java

### Configuration Files

- pom.xml
- src/main/resources/application.properties
- src/main/resources/application-dev.properties
- src/main/resources/application-test.properties

### Spring Profiles

Development:
- Profile: dev
- Database: banking_db
- Username: banking_user
- Password variable: BANKING_DB_PASSWORD
- Connection pool: BankingDevPool

Testing:
- Profile: test
- Database: banking_test_db
- Username: banking_test_user
- Password variable: BANKING_TEST_DB_PASSWORD
- Connection pool: BankingTestPool

Both database connections have been successfully verified.

### Connection Pool Configuration

- Maximum pool size: 20
- Minimum idle connections: 2
- Connection timeout: 30000 ms
- Idle timeout: 600000 ms
- Maximum connection lifetime: 1800000 ms

These are initial settings and will be evaluated
during performance benchmarking.

### Automated Testing

Test class:
BankingTransactionApplicationTests.java

Implemented tests:
1. contextLoads()
2. connectsToCorrectTestDatabase()
3. connectsWithCorrectTestUser()

Verified results:
- Tests executed: 3
- Passed: 3
- Failures: 0
- Errors: 0
- Skipped: 0

### Build Verification

- Maven validation: Passed
- Dependency resolution: Passed
- Java compilation: Passed
- Maven clean: Passed after troubleshooting
- Maven package: Passed
- Executable JAR execution: Passed

Generated artifact:
target/banking-transaction-system-1.0.0-SNAPSHOT.jar

Verified JAR size: 13213133 bytes
Verified build duration: 9.079 seconds
Verified application startup time: 1.448 seconds

### Security

- Database passwords are supplied through environment variables.
- Actual passwords must never be committed to Git.
- Development and testing databases remain isolated.
- Automatic SQL script initialization is disabled.
- Environment variables must be restored in new terminal sessions.

### Previous Phase Verification Update

The reusable database/permissions.sql script was
successfully executed in both development and testing
databases during Phase 07.

### Remaining Work

- Complete Phase 08 documentation and Git checkpoint.
- Phase 09: Data Models and Repository Layer.
- Banking transaction processing logic is not yet implemented.
---

## Phase 09 - Data Models and Repository Layer Checkpoint

### Java Enums Implemented

1. AccountStatus
2. TransactionType
3. TransactionStatus
4. TransactionChannel
5. ErrorCategory

### Database Models Implemented

1. Customer
2. Account
3. Transaction
4. TransactionAudit
5. FailedTransaction

### Data Transfer Objects

1. TransactionRequest
2. TransactionResult

### Model Design Decisions

- Immutable models using private final fields.
- Constructor-based initialization.
- Getter methods for accessing model data.
- BigDecimal for monetary values.
- OffsetDateTime for PostgreSQL TIMESTAMPTZ columns.
- Long wrapper type for nullable account IDs.
- Raw request fields use String to preserve invalid inputs.
- Enums represent validated values and error categories.
- Internal database IDs and external transaction IDs
  are maintained separately.

### Repository Classes Implemented

CustomerRepository:
- findById()
- findAll()

AccountRepository:
- findById()
- findByAccountNumber()
- findByCustomerId()
- findAll()

TransactionRepository:
- findById()
- findByTransactionId()
- findByAccountId()
- findByStatus()
- count()

TransactionAuditRepository:
- findById()
- findByTransactionId()
- count()

FailedTransactionRepository:
- findById()
- findByTransactionId()
- findByErrorCategory()
- count()

### Repository Architecture

- Spring JdbcTemplate for database operations.
- Constructor dependency injection.
- @Repository annotation for Spring-managed components.
- RowMapper for database-to-Java object conversion.
- Parameterized SQL queries.
- Optional for single-record retrieval.
- List for multiple-record retrieval.
- Read-only repository operations currently implemented.

### Verified Compilation

- Total Java source files: 19
- Compilation result: BUILD SUCCESS
- Compilation duration: 2.428 seconds

### Verified Automated Tests

| Test Class | Tests Passed |
|---|---:|
| BankingTransactionApplicationTests | 3 |
| CustomerRepositoryTest | 3 |
| AccountRepositoryTest | 7 |
| TransactionRepositoryTest | 8 |
| TransactionAuditRepositoryTest | 5 |
| FailedTransactionRepositoryTest | 6 |
| Total | 32 |

- Failures: 0
- Errors: 0
- Skipped: 0
- Pass rate: 100%
- Regression build duration: 5.514 seconds
- Maven test result: BUILD SUCCESS

### Test Database Safety

- Real PostgreSQL integration testing.
- Test profile and dedicated database user.
- Database name and username verified before fixture insertion.
- Temporary test fixtures created programmatically.
- Automatic rollback using @Transactional.
- All five test database tables verified empty after testing.

### Development Database Verification

- Customers: 4
- Accounts: 5
- Total account balance: INR 55000.00
- Transactions: 0
- Audit records: 0
- Failure records: 0

Development database record counts and total balance
remain unchanged after repository testing.

### Remaining Work

- Complete Phase 09 documentation and Git checkpoint.
- Implement transaction validation and banking business logic.
- Implement repository write operations.
- Implement transaction boundaries and rollback handling.
- Implement pessimistic database locking.
- Implement application-level idempotency.
- Implement multi-threaded transaction processing.

Repository retrieval tests do not establish actual
banking transaction correctness or concurrency safety.

### Next Phase

Phase 10 - Core Transaction Processing
---

## Phase 10 - Takeover Checkpoint (2026-12-04)

- Current phase: Phase 10 - Core Transaction Processing.
- Completed: validation, custom exceptions, constants,
  ValidatedTransaction, and repository write operations
  (CORE-01 to CORE-04.3).
- Verified regression: 100 tests passed, 0 failures.
- Git branch: master. Phase 10 work is uncommitted at this
  checkpoint.
- Next milestone: CORE-04 - Transaction Service Layer, awaiting
  developer confirmation.
- Status mapping: ADR-018 (ACCEPTED). It supersedes the FAILED
  definition in section 11:
  - REJECTED: Invalid input at the validation stage.
  - FAILED: A valid request that cannot complete because of
    business rules (not found, inactive, insufficient balance,
    balance limit) or a technical failure with confirmed rollback.
  - SUCCESS: Confirmed database commit only.
- Open decision: ADR-019 (two-phase persistence) in
  ARCHITECTURE_DECISIONS.md.

---

## Phase 11 - Database Environments (Updated 2026-12-04)

| Environment | Database | Username | Password variable | Spring profile |
|---|---|---|---|---|
| Development | banking_db | banking_user | BANKING_DB_PASSWORD | dev |
| Testing | banking_test_db | banking_test_user | BANKING_TEST_DB_PASSWORD | test |
| Benchmark | banking_benchmark_db | banking_benchmark_user | BANKING_BENCHMARK_DB_PASSWORD | benchmark |

- Each user can connect only to its own database.
- Benchmark data is generated by the simulator and reset between
  runs. seed.sql is not loaded into the benchmark database.
- Environment variables apply only to the PowerShell window where
  they are set. Maven and the application must be started from that same
  window.
