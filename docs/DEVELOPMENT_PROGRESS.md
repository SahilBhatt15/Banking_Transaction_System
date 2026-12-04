
# Development Progress

## 1. Current Project Status

- Last Updated: 2026-12-03
- Developer: Sahil Bhatt
- Current Phase: Phase 06 - Repository Initialization
- Current Step: INIT-10.2 - Create DEVELOPMENT_PROGRESS.md
- Overall Status: IN_PROGRESS

## 2. Status Definitions

| Status | Meaning |
|---|---|
| NOT_STARTED | Implementation has not started |
| IN_PROGRESS | Development is currently ongoing |
| BLOCKED | An unresolved issue prevents progress |
| IMPLEMENTED | Code exists but verification is pending |
| VERIFIED | Required verification has succeeded |
| COMPLETED | Implementation, verification, and documentation are complete |

## 3. Development Roadmap

| Phase | Description | Status |
|---|---|---|
| 01 | Mentorship Protocol | COMPLETED |
| 02 | Assignment Understanding | COMPLETED |
| 03 | Technical Fundamentals | COMPLETED |
| 04 | Technology Stack and Architecture | COMPLETED |
| 05 | Development Environment Setup | COMPLETED |
| 06 | Repository Initialization | IN_PROGRESS |
| 07 | Database Design and Setup | NOT_STARTED |
| 08 | Java Application Foundation | NOT_STARTED |
| 09 | Domain Models and Repositories | NOT_STARTED |
| 10 | Core Banking Operations | NOT_STARTED |
| 11 | Database Transactions and Locking | NOT_STARTED |
| 12 | Idempotency | NOT_STARTED |
| 13 | Multithreading | NOT_STARTED |
| 14 | Logging, Auditing and Exceptions | NOT_STARTED |
| 15 | Automated Testing | NOT_STARTED |
| 16 | SQL Reporting and Optimization | NOT_STARTED |
| 17 | Simulator and Performance Benchmarking | NOT_STARTED |
| 18 | Optional REST API and Demonstration | NOT_STARTED |
| 19 | Documentation and Packaging | NOT_STARTED |
| 20 | Final Audit and Technical Evaluation | NOT_STARTED |

## 4. Environment Verification

| Component | Version / Result | Evidence |
|---|---|---|
| Windows | Windows 11 | User confirmation |
| Java | Temurin 21.0.13.1 LTS | java -version output |
| Java Compiler | Java 21 | User-confirmed javac output |
| Maven | 3.10.2 | mvn -version output |
| Git | 2.54.0.windows.1 | git --version output |
| Git Username | Configured | User-confirmed configuration output |
| Git Email | Configured | User-confirmed configuration output |
| PostgreSQL | 17.12 | SELECT version() output |
| VS Code | Working | User confirmation |
| Java Extension Pack | Installed | User confirmation |
| pgAdmin 4 | Working | Successful database query |
| Docker | Not installed | User confirmation |

Docker is optional. A dedicated local PostgreSQL test
database will be used for integration testing.

## 5. Repository Initialization Progress

| Step ID | Objective | Status |
|---|---|---|
| INIT-01 | Create project folder | COMPLETED |
| INIT-02 | Open project in VS Code | COMPLETED |
| INIT-03 | Open integrated terminal | COMPLETED |
| INIT-04 | Verify working directory | VERIFIED |
| INIT-05 | Initialize Git repository | COMPLETED |
| INIT-06 | Verify Git status | VERIFIED |
| INIT-07 | Create .gitignore | COMPLETED |
| INIT-08 | Create README.md | COMPLETED |
| INIT-09 | Create docs directory | COMPLETED |
| INIT-10.1 | Create PROJECT_CONTEXT.md | COMPLETED |
| INIT-10.2 | Create DEVELOPMENT_PROGRESS.md | IN_PROGRESS |
| INIT-10.3 | Create REQUIREMENTS_CHECKLIST.md | NOT_STARTED |
| INIT-10.4 | Create ARCHITECTURE_DECISIONS.md | NOT_STARTED |
| INIT-10.5 | Create KNOWN_ISSUES.md | NOT_STARTED |
| INIT-11 | Stage initial approved files | NOT_STARTED |
| INIT-12 | Create initial Git commit | NOT_STARTED |

## 6. Confirmed Project Location

<local workspace>\banking-transaction-system2

## 7. Current Project Structure

banking-transaction-system2/
├── .git/
├── .gitignore
├── README.md
└── docs/
    ├── PROJECT_CONTEXT.md
    └── DEVELOPMENT_PROGRESS.md (current step)

## 8. Git Checkpoint

- Git Repository: Initialized
- Latest Commit: None
- Initial Commit: Pending

## 9. Implementation and Testing Status

- Database schema: NOT_STARTED
- Java application: NOT_STARTED
- Deposit operation: NOT_STARTED
- Withdrawal operation: NOT_STARTED
- Transfer operation: NOT_STARTED
- Concurrency protection: NOT_STARTED
- Idempotency: NOT_STARTED
- Automated testing: NOT_STARTED
- SQL reports: NOT_STARTED
- Performance benchmarking: NOT_STARTED

No application execution, automated test results, or
benchmark measurements have been recorded yet.

## 10. Known Blockers

No active development blockers have been reported.

Docker is unavailable but is not required for the
selected local development workflow.

## 11. Next Recommended Action

After confirming PROJECT_CONTEXT.md and
DEVELOPMENT_PROGRESS.md, create:

docs/REQUIREMENTS_CHECKLIST.md

Continue using the one-step-at-a-time development protocol.

---

## 12. Repository Initialization Checkpoint

- Date: 2026-12-03
- Phase: 06 - Repository Initialization
- Current Step: INIT-12.3
- Steps INIT-01 through INIT-12.2: COMPLETED
- Persistent documentation files: 5 out of 5 created
- Git repository: Initialized and verified
- Git branch: master
- Latest verified commit: e426ef8
- Commit message: chore: initialize project repository
- Files committed: 7
- Insertions: 1499

### Verification Evidence

Git status after initial commit:

    On branch master
    nothing to commit, working tree clean

### Pending Action

Commit this documentation checkpoint update.

### Next Development Phase

Phase 07 - Database Design, ER Model and Database Setup.

### Current Blockers

None.

### Implementation Status

Application source code and database schema are not yet
implemented. No banking operations, automated tests, or
performance benchmarks have been executed.

This checkpoint supersedes earlier progress entries.
---

## Phase 07 - Database Development Checkpoint

### Progress

| Step | Task | Status |
|---|---|---|
| DB-01 | Understand database fundamentals | Completed |
| DB-02 | Open pgAdmin 4 | Completed |
| DB-03 | Verify PostgreSQL server connection | Completed |
| DB-04 | Create development database | Completed |
| DB-05 | Create application database user | Completed |
| DB-06 | Verify application connectivity | Completed |
| DB-07 | Understand table relationships | Completed |
| DB-08 | Finalize database schema | Completed |
| DB-09 | Create database directory | Completed |
| DB-10 | Create schema.sql | Completed |
| DB-11 | Execute database schema | Completed |
| DB-12 | Verify constraints, indexes and permissions | Completed |
| DB-13 | Create seed.sql | Completed |
| DB-14 | Insert sample data | Completed |
| DB-15 | Verify sample data and balances | Completed |
| DB-16 | Generate and export ER diagram | Completed |
| DB-17 | Configure and verify separate test database | Completed |
| DB-18 | Update documentation and commit | In Progress |

### Verified Results

- Development database: banking_db
- Testing database: banking_test_db
- Database tables: 5
- Primary keys: 5
- Foreign keys: 5
- Unique constraints: 3
- CHECK entries: 36, including NOT NULL checks
- Indexes: 16
- Development customers: 4
- Development accounts: 5
- Initial total account balance: INR 55000.00
- Initial transaction records: 0
- Initial test database records: 0
- Database connectivity: Verified
- Database isolation: Verified
- Negative balance prevention: Passed
- Duplicate transaction ID prevention: Passed
- Foreign key enforcement: Passed

### Artifacts Created

- database/schema.sql
- database/seed.sql
- database/permissions.sql
- docs/ER_DIAGRAM.png

### Pending Activities

- Verify reusable permissions.sql execution.
- Complete persistent documentation updates.
- Create Phase 07 Git checkpoint.

### Current Phase

Phase 07 - Database Development

Status: Final documentation and checkpoint in progress.

### Next Phase

Phase 08 - Java Project Foundation

Do not start Phase 08 until the Phase 07 checkpoint
has been completed and verified.

---

## Phase 07 - Final Completion Record

- Completion date: 2026-12-03
- Phase: 07 - Database Development
- Status: COMPLETED

### Final Verification

- Development database: Verified
- Testing database: Verified
- Database schema: Verified
- Constraints and indexes: Verified
- Development seed data: Verified
- Database permissions: Verified
- Cross-database isolation: Verified
- ER diagram: Created
- All five persistent documentation files: Updated

### Permissions Script Verification

- Development database execution: Passed
- Testing database execution: Passed

The previous pending permissions script verification
is now resolved.

### Git Checkpoint

- Commit ID: c62c491
- Commit message:
  feat: implement and verify PostgreSQL database foundation
- Branch: master
- Checkpoint: Verified

### Final Phase Status

All Phase 07 database development activities are complete.
The final documentation checkpoint remains to be committed.

### Next Phase

Phase 08 - Java Project Foundation

### Resume Instructions

Resume from Phase 08 after committing and verifying
this documentation checkpoint.

Do not recreate the existing databases, tables, users,
or seed data.
---

## Phase 08 - Java Project Foundation Checkpoint

### Development Progress

| Step | Task | Status |
|---|---|---|
| JAVA-01 | Maven configuration and dependencies | Completed |
| JAVA-02 | Java application class and compilation | Completed |
| JAVA-03 | Application profiles and environment variables | Completed |
| JAVA-04 | Spring Boot and PostgreSQL connectivity | Verified |
| JAVA-05 | Package structure and JUnit integration tests | Completed |
| JAVA-06 | Executable JAR build and runtime verification | Completed |
| JAVA-07 | Persistent documentation and Git checkpoint | In Progress |

### Verified Test Results

- Total tests: 3
- Passed: 3
- Failures: 0
- Errors: 0
- Skipped: 0
- Test pass rate: 100%

### Verified Build Results

- Maven validation: SUCCESS
- Dependency resolution: SUCCESS
- Java compilation: SUCCESS
- Maven clean: SUCCESS after troubleshooting
- Maven package: SUCCESS
- Standalone JAR execution: SUCCESS
- Build duration: 9.079 seconds
- Application startup time: 1.448 seconds
- Executable JAR size: 13213133 bytes

### Database Integration

- Development database connectivity: Verified
- Testing database connectivity: Verified
- Spring profile isolation: Verified
- HikariCP connection pooling: Verified
- Environment-based database credentials: Configured

### Resolved Issues

1. XML declaration formatting error in pom.xml.
2. Java package and directory mismatch.
3. Maven clean failure caused by ReadOnly attributes
   on generated target directories.

### Non-Blocking Warnings

- Mockito dynamic Java agent loading warning.
- Current Java 21 build and tests remain successful.

### Current Phase

Phase 08 - Java Project Foundation

Implementation and verification completed.
Documentation and Git checkpoint are in progress.

### Next Phase

Phase 09 - Data Models and Repository Layer

Do not start Phase 09 until the Phase 08
documentation and Git checkpoint are complete.
---

## Phase 08 - Final Completion Record

- Completion date: 2026-12-03
- Phase: 08 - Java Project Foundation
- Implementation status: COMPLETED
- Verification status: PASSED

### Final Verification

- Maven project configuration: Verified
- Spring Boot 3.5.16: Verified
- Java 21 compilation: Passed
- Development database connectivity: Verified
- Testing database connectivity: Verified
- HikariCP connection pooling: Verified
- Environment-specific Spring profiles: Verified
- JUnit integration tests: 3/3 passed
- Maven packaging: BUILD SUCCESS
- Executable JAR generation: Verified
- Standalone JAR execution: Verified
- Persistent documentation: Updated

### Git Checkpoint

- Commit ID: d9a5a92
- Branch: master
- Commit message:
  feat: initialize Spring Boot application and verify database integration
- Files changed: 12
- Insertions: 714
- Deletions: 5

### Known Issues

- Maven clean filesystem issue: Resolved.
- Mockito dynamic agent warning: Non-blocking.
- No blocking issues reported.

### Next Phase

Phase 09 - Data Models and Repository Layer

### Resume Instructions

- Commit and verify this final documentation checkpoint.
- Continue with the existing Spring Boot project.
- Reuse the existing PostgreSQL databases.
- Restore database password environment variables if required.
- Implement Java models according to database/schema.sql.
- Implement repositories using Spring JdbcTemplate.
- Do not recreate the project or database schema.

---

## Phase 09 - Data Models and Repository Layer Checkpoint

### Development Progress

| Step | Task | Status |
|---|---|---|
| MODEL-01 | Create and compile five Java enums | Completed |
| MODEL-02 | Create database models and DTOs | Completed |
| REPO-01 | Implement five read-only repositories | Completed |
| REPO-02 | Repository integration and regression testing | Completed |
| REPO-03 | Persistent documentation and Git checkpoint | In Progress |

### Implementation Summary

- Java enums: 5
- Database models: 5
- Data transfer objects: 2
- Repository classes: 5
- Application and configuration classes: 2
- Total Java source files: 19
- Total test classes: 6

### Verified Regression Test Results

| Test Class | Passed | Failures | Errors |
|---|---:|---:|---:|
| BankingTransactionApplicationTests | 3 | 0 | 0 |
| CustomerRepositoryTest | 3 | 0 | 0 |
| AccountRepositoryTest | 7 | 0 | 0 |
| TransactionRepositoryTest | 8 | 0 | 0 |
| TransactionAuditRepositoryTest | 5 | 0 | 0 |
| FailedTransactionRepositoryTest | 6 | 0 | 0 |
| Total | 32 | 0 | 0 |

- Tests executed: 32
- Tests passed: 32
- Failures: 0
- Errors: 0
- Skipped: 0
- Pass rate: 100%
- Regression build duration: 5.514 seconds
- Maven result: BUILD SUCCESS

### Database Verification

Testing database:
- All five tables verified empty after testing.
- Automatic test data rollback verified.

Development database:
- Customers: 4
- Accounts: 5
- Total account balance: INR 55000.00
- Transactions: 0
- Audit records: 0
- Failure records: 0
- Baseline record counts and total balance unchanged.

### Resolved Issues

Issue:
FailedTransaction.java was not saved before compilation.

Impact:
Six compilation errors in FailedTransactionRepository.java.

Resolution:
Saved the source file and executed mvn compile again.

Verification:
19 Java source files compiled successfully.
BUILD SUCCESS in 2.428 seconds.

### Current Phase

Phase 09 - Data Models and Repository Layer

Implementation: Completed.
Repository testing: Passed.
Documentation and Git checkpoint: In progress.

### Next Phase

Phase 10 - Core Transaction Processing

Upcoming implementation:
- Transaction request validation.
- Custom banking exceptions.
- Repository write operations.
- Deposit processing.
- Withdrawal processing.
- Fund transfer processing.

Financial transaction correctness and concurrency safety
remain to be implemented and verified.

Do not start Phase 10 until the Phase 09 documentation
and Git checkpoint are complete.
---

## Phase 09 - Final Completion Record

- Completion date: 2026-12-03
- Phase: 09 - Data Models and Repository Layer
- Implementation status: COMPLETED
- Verification status: PASSED

### Final Implementation Summary

- Java enums: 5
- Database models: 5
- Data transfer objects: 2
- Read-only repositories: 5
- Total application Java source files: 19
- Total automated test classes: 6

### Final Verification

- Java compilation: BUILD SUCCESS
- Repository integration testing: Passed
- Complete regression testing: Passed
- Total tests executed: 32
- Tests passed: 32
- Failures: 0
- Errors: 0
- Skipped: 0
- Regression build duration: 5.514 seconds
- Automatic test fixture rollback: Verified
- Test database tables: Empty
- Development database baseline counts and total balance:
  Unchanged
- All five persistent documentation files: Updated

### Git Checkpoint

- Commit ID: e646c0f
- Branch: master
- Commit message:
  feat: implement banking data models and repository layer
- Files changed: 27
- Insertions: 2395
- Deletions: 5
- New Java files: 22

### Known Issues

- Unsaved FailedTransaction.java compilation error: Resolved.
- Mockito dynamic agent warning: Non-blocking.
- No blocking issues reported.

### Next Phase

Phase 10 - Core Transaction Processing

### Resume Instructions

- Commit and verify this final documentation checkpoint.
- Continue using the existing Java models and repositories.
- Implement transaction validation and custom exceptions.
- Implement repository write operations.
- Implement deposit, withdrawal and transfer business logic.
- Preserve BigDecimal monetary precision.
- Maintain strict database environment isolation.
- Preserve all existing regression tests.
- Prioritize financial correctness over performance.

Actual financial transaction correctness, atomicity,
idempotency and concurrency safety remain pending.
---

## Phase 10 - Takeover Checkpoint (CORE-01 to CORE-04.3)

Date: 2026-12-04

Development continued in a new assistant session. The existing
project was inspected and preserved; nothing was regenerated.

### Work Present Before the Takeover (Uncommitted)

- Custom exception hierarchy: BankingException and six subclasses
  (InvalidTransaction, AccountNotFound, AccountInactive,
  InsufficientBalance, BalanceLimitExceeded, DuplicateTransaction).
- util/MonetaryConstants and util/TransactionConstants.
- model/ValidatedTransaction.
- service/TransactionRequestValidator with NUL-character rejection
  for transaction IDs and account numbers.
- Repository write operations using
  @Transactional(propagation = MANDATORY):
  - AccountRepository: findByIdForUpdate (SELECT ... FOR UPDATE),
    updateBalance.
  - TransactionRepository: insertProcessingTransaction,
    updateValidatedDetails, updateFinalStatus.
  - TransactionAuditRepository: insertAudit.
  - FailedTransactionRepository: insertFailure.
- Four repository write test classes and the validator test class.

### Changes Made During the Takeover

- Added three validator tests that build the NUL character with
  (char) 0 concatenation:
  - shouldRejectTransactionIdContainingNulCharacter
  - shouldRejectSourceAccountContainingNulCharacter
  - shouldRejectDestinationAccountContainingNulCharacter
- No production code was changed.

### Verified Test Results

Targeted run: mvn "-Dtest=TransactionRequestValidatorTest" test
- Tests: 51, Failures: 0, Errors: 0, Skipped: 0

Full regression: mvn test
- Tests: 100, Failures: 0, Errors: 0, Skipped: 0
- Build duration: 6.249 seconds
- Maven result: BUILD SUCCESS

| Test Class | Tests |
|---|---:|
| BankingTransactionApplicationTests | 3 |
| CustomerRepositoryTest | 3 |
| AccountRepositoryTest | 7 |
| AccountRepositoryWriteTest | 4 |
| TransactionRepositoryTest | 8 |
| TransactionRepositoryWriteTest | 6 |
| TransactionAuditRepositoryTest | 5 |
| TransactionAuditRepositoryWriteTest | 3 |
| FailedTransactionRepositoryTest | 6 |
| FailedTransactionRepositoryWriteTest | 4 |
| TransactionRequestValidatorTest | 51 |
| Total | 100 |

The earlier figure of 97 tests predates the three NUL tests.

### Verified Database Safety

- Test log confirmed connection to banking_test_db as
  banking_test_user (BankingTestPool).
- All write test classes verify current_database() and
  current_user before inserting fixtures, and roll back
  through class-level @Transactional.
- After the full run, all five test tables contained 0 rows.
- The development database was not accessed.

### Next Milestone

CORE-04 - Transaction Service Layer (awaiting confirmation).
See KNOWN_ISSUES.md Phase 10 for the risks that CORE-04 must
address.

---

## Phase 10 - CORE-04.1 Idempotent Transaction ID Claim

Date: 2026-12-04

### Implemented

- TransactionRepository.claimTransactionId(ValidatedTransaction):
  INSERT ... ON CONFLICT (transaction_id) DO NOTHING RETURNING id.
  It stores validated values at claim time.
- model/ClaimOutcome: CLAIMED, DUPLICATE_COMPLETED,
  DUPLICATE_IN_PROGRESS, DUPLICATE_CONFLICT.
- model/TransactionClaimResult: immutable claim outcome.
- service/TransactionClaimService: runs the claim in its own
  TransactionTemplate (REQUIRES_NEW, READ COMMITTED) that commits
  before any financial work. It classifies duplicates by comparing
  validated values and logs event=TRANSACTION_CLAIM.

### Tests Added

- TransactionRepositoryWriteTest: 2 claim tests (rolled back).
- TransactionClaimServiceTest: 12 tests (7 scenarios, plus the
  concurrency scenario repeated 5 times).
  - The class is not @Transactional because claims commit.
  - It verifies the database identity before testing and before
    cleanup.
  - It deletes only rows with its unique per-test ID prefix.
- Concurrency scenario: 10 threads with the same transaction ID,
  released together by a CountDownLatch with timeouts.
  - Result in all 5 repetitions: exactly 1 CLAIMED,
    9 DUPLICATE_IN_PROGRESS and 1 database row.

### Verified Results

- mvn test: 114 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 7.615 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.
- Development database: not accessed.

### Next Milestone

CORE-04.2 - Deposit processing.

---

## Phase 10 - CORE-04.2 Deposit Processing

Date: 2026-12-04

### Implemented

service/TransactionProcessingService.process(ValidatedTransaction):

1. Claims the transaction ID (committed, TransactionClaimService).
2. Runs the financial transaction (TransactionTemplate,
   REQUIRES_NEW, READ COMMITTED):
   - Resolves the account and locks it with SELECT FOR UPDATE.
   - Checks ACTIVE status after locking.
   - Checks the maximum balance limit.
   - Updates the balance and stores the validated details.
   - Marks the row SUCCESS and writes the audit row, then commits.
3. On BankingException, DataAccessException or another runtime
   error, the financial work is rolled back. FAILED status, the
   failed_transactions row and the audit row are then written in a
   separate transaction (ADR-019).
4. Duplicates follow ADR-018. A completed duplicate replays the
   original status and its recorded error category.

WITHDRAWAL and TRANSFER currently throw
UnsupportedOperationException before the claim, so no PROCESSING
row is created. This is removed in CORE-04.3 and CORE-04.4.

Structured log events: TRANSACTION_CLAIM, TRANSACTION_COMPLETED,
DUPLICATE_TRANSACTION, TRANSACTION_DATABASE_ERROR,
TRANSACTION_INTERNAL_ERROR, FAILURE_RECORDING_ERROR.

### Tests Added - DepositProcessingTest (14)

- Successful deposit with balance, row state, audit and no failure.
- FAILED for ACCOUNT_NOT_FOUND, ACCOUNT_INACTIVE and
  BALANCE_LIMIT_EXCEEDED. Balance unchanged; failure and audit
  rows persisted after rollback.
- Duplicate replay of SUCCESS (credited once) and FAILED
  (original category).
- REJECTED / DUPLICATE_TRANSACTION for a conflicting duplicate.
- Unsupported type creates no row.
- 10 concurrent deposits with distinct IDs, repeated 3 times:
  every deposit applied (lost-update check).
- 10 concurrent submissions of the same ID, repeated 3 times:
  exactly one credit.

### Lock Mutation Check

- FOR UPDATE was temporarily removed from findByIdForUpdate, and
  the concurrent deposit test was run.
- Result: 3/3 runs failed. The expected balance was 2000.00; the
  actual balances were 1500.00, 1600.00 and 1600.00 (lost updates).
- The file was restored with git checkout, and the full suite
  passed afterwards.
- This shows the test detects a missing row lock.

### Verified Results

- mvn test: 128 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 6.651 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.
- Development database: not accessed.

### Next Milestone

CORE-04.3 - Withdrawal processing, including the mandatory
10000 / 7000 / 5000 concurrent withdrawal test.

---

## Phase 10 - CORE-04.3 Withdrawal Processing

Date: 2026-12-04

### Implemented

- TransactionProcessingService now dispatches DEPOSIT and WITHDRAWAL
  inside the financial transaction.
- executeWithdrawal does the following:
  - Locks the source account with SELECT FOR UPDATE.
  - Checks ACTIVE status after locking.
  - Fails with INSUFFICIENT_BALANCE when balance < amount.
  - Debits the balance and stores the validated details.
  - Marks the row SUCCESS and writes the audit row.
- Insufficient balance is FAILED / INSUFFICIENT_BALANCE (ADR-018).
- TRANSFER is still rejected before the claim until CORE-04.4.

### Test Refactoring

- Added ProcessingIntegrationTestSupport, an abstract base for the
  committed-data processing tests. It provides guarded fixtures,
  foreign-key-ordered cleanup, a latch-based concurrent runner and
  shared assertions.
- DepositProcessingTest now extends it. Its assertions are
  unchanged, except that the unsupported-type test now uses TRANSFER.

### Tests Added - WithdrawalProcessingTest (33)

- Success, entire-balance withdrawal, insufficient balance by 0.01,
  inactive account, account not found, and duplicate replays.
- Mandatory assignment scenario, repeated 20 times:
  - Balance 10000, concurrent withdrawals of 7000 and 5000.
  - Exactly one succeeds; the other is FAILED /
    INSUFFICIENT_BALANCE.
  - The final balance matches the winner (3000 or 5000).
  - Observed in a separate run: 7000 won 5 times and 5000 won
    15 times, so both orderings were exercised.
- High contention, repeated 3 times: ten withdrawals of 300 from
  1000 leave exactly 3 successes and a final balance of 100.
- Mixed concurrent deposits and withdrawals, repeated 3 times:
  balance conservation verified.

### Lock Mutation Check

- FOR UPDATE was temporarily removed, and the mandatory scenario
  was run.
- Result: 20/20 runs failed with "Exactly one must succeed -
  expected 1 but was 2". Both withdrawals succeeded on a balance
  of 10000.
- The file was restored with git checkout.

### Verified Results

- mvn test: 161 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 7.489 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.
- Development database: not accessed.

### Next Milestone

CORE-04.4 - Transfer processing with ascending account ID lock
ordering and a deadlock test.

---

## Phase 10 - CORE-04.4 Transfer Processing

Date: 2026-12-04

### Implemented

- executeTransfer runs in one financial transaction:
  - Resolves both account IDs.
  - Locks both rows in ascending account_id order (ADR-009),
    whatever the transfer direction.
  - Checks that both accounts are ACTIVE, that the source balance
    is sufficient and that the destination balance limit holds.
  - Debits and credits, stores the validated details, marks SUCCESS
    and writes the audit row.
- The pre-claim UnsupportedOperationException guard was removed. All
  three transaction types are now processed.
- Lock helpers were refactored into resolveAccountId, lockAccount and
  requireActive.

### Tests Added

TransferProcessingTest (17):
- Success in both ID directions, with row and audit checks.
- FAILED for INSUFFICIENT_BALANCE, inactive source, inactive
  destination, missing source, missing destination and
  BALANCE_LIMIT_EXCEEDED. Neither balance changes.
- Duplicate ID: transferred once.
- Deadlock check, repeated 5 times: 10 concurrent opposing
  transfers (X to Y and Y to X). All SUCCESS, zero DATABASE_ERROR,
  balances return to start.
- Transfer ring across three accounts, repeated 3 times: total
  conserved, no negative balance.

TransferAtomicityTest (1):
- A Mockito spy (@MockitoSpyBean) makes the destination credit throw
  after the source debit has executed. The debit execution is
  verified, and the result is FAILED / DATABASE_ERROR with both
  balances unchanged. This proves rollback of a partial write.

DepositProcessingTest: the obsolete unsupported-type test was
removed (13 tests).

### Lock Order Mutation Check

- The service was backed up, and locking was changed to
  source-first. The opposing-transfer test was then run.
- Result: 4/5 runs failed. PostgreSQL logged "deadlock detected"
  58 times, and each failing run had 5 to 8 transfers fail with
  DATABASE_ERROR.
- The file was restored from the backup (hash verified). With
  ascending ordering, 5/5 runs pass with zero deadlocks.

### Verified Results

- mvn test: 178 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 9.029 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.
- Development database: not accessed.

### Next Milestone

CORE-04.5 - Request entry point and rejection persistence for
invalid requests: REJECTED rows, failure records and the
insertProcessingTransaction duplicate handling from RISK-001.

---

## Phase 10 - CORE-04.5 Request Entry Point and Rejection Persistence

Date: 2026-12-04

### Implemented

- TransactionProcessingService.processRequest(TransactionRequest) is
  the main entry point. It validates the request, then calls
  process(ValidatedTransaction).
- On InvalidTransactionException, the following are recorded in one
  separate transaction, and no account is read or locked:
  - a REJECTED row with transaction_id = NULL (ADR-020)
  - a failure row with the validation category
  - an audit row
- TransactionRepository.insertRejectedTransaction stores sanitized,
  length-limited raw fields, including requested_amount.
- TransactionRepository.sanitizeForRecord replaces all control
  characters, to prevent log injection.
- New constant: TransactionConstants.MAX_REQUESTED_AMOUNT_LENGTH = 100.
- Structured log event added: REJECTION_RECORDING_ERROR.

### Test Support Change

ProcessingIntegrationTestSupport takes a MAX(id) snapshot before each
test. Cleanup also deletes NULL-ID rows created after that snapshot,
in foreign key order.

### Tests Added - RejectionProcessingTest (8)

- A valid raw request is normalized and processed to SUCCESS.
- REJECTED is recorded for INVALID_AMOUNT, SAME_ACCOUNT_TRANSFER,
  INVALID_TRANSACTION_TYPE, INVALID_CHANNEL and a null request.
  Each has a row, a failure row and an audit row, and no balance
  changes.
- A corrected request can reuse the ID of a rejected request.
- An invalid request reusing a committed ID is rejected safely, and
  the original is untouched.
- Hostile input is stored safely: NUL characters, CR/LF and a
  5000-character amount.

### Verified Results

- mvn test: 186 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 11.195 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.
- Development database: not accessed.

### Core Transaction Processing Status

CORE-04 (Transaction Service Layer) is complete: validation, claim,
deposit, withdrawal, transfer, rejection, failure persistence and
duplicate handling.

### Next Milestone

CORE-05 - Bounded ThreadPoolExecutor and transaction simulator.

---

## Phase 11 - CORE-05.1 Bounded Transaction Executor

Date: 2026-12-04

### Implemented

- concurrency/TransactionExecutor:
  - ThreadPoolExecutor with fixed workers (core = max).
  - Bounded ArrayBlockingQueue.
  - Callable tasks returning Future<TransactionResult>.
  - Blocking backpressure through a Semaphore (ADR-021).
  - Named worker threads (txn-worker-N).
  - Graceful shutdown that never cancels in-flight work.
- Benchmark environment files (ADR-022):
  - database/permissions.sql: banking_benchmark_db branch.
  - src/main/resources/application-benchmark.properties
    (password from BANKING_BENCHMARK_DB_PASSWORD).

### Tests Added

TransactionExecutorTest (8, no database):
- Every request is processed and its result returned (1000 requests).
- Never more than the configured workers run at once.
- The submitter blocks when the pool and queue are full, and is not
  rejected.
- No rejection under 20,000 rapid submissions at minimal capacity
  (regression test for the permit release window).
- Capacity is released when the processor throws.
- Shutdown finishes accepted work and rejects new work.
- Named worker threads; invalid configuration is rejected.

ExecutorProcessingIntegrationTest (1, test database):
- 400 opposing transfers through 5 workers, all SUCCESS.
- Balances return to start.
- Audit thread_name values are txn-worker-N, at most 5 distinct.

### Race Condition Found and Fixed

- The first version sized the queue as exactly queueCapacity.
- A mutation run with that sizing failed 3/3 times with
  RejectedExecutionException.
- Fixed with queueCapacity + workers physical slots (ADR-021).

### Verified Results

- mvn test: 195 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 10.860 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.
- Development database: not accessed.

### Pending

- The developer creates banking_benchmark_db and
  banking_benchmark_user (requires postgres admin).
- CORE-05.2: transaction simulator (seeded, reproducible workload).
- CORE-05.3: benchmark runner (1/5/10/20 workers, 50,000+ requests).

---

## Phase 11 - Benchmark Database Setup Verification (ADR-022)

Date: 2026-12-04

The developer created the database as postgres:

- banking_benchmark_user
- banking_benchmark_db
- schema.sql applied
- permissions.sql applied

The first permissions.sql run did not take effect. A verification
check found no table privileges, and banking_test_user could still
connect. The developer re-ran the script with
`psql -d banking_benchmark_db -f database/permissions.sql`.

### Verified Results

| Check | Result |
|---|---|
| Identity | banking_benchmark_db / banking_benchmark_user |
| Superuser | false |
| Tables / indexes | 5 / 16 |
| Initial rows (all five tables) | 0 |
| SELECT, INSERT, UPDATE, DELETE, TRUNCATE | Granted |
| Sequence USAGE | Granted |
| Benchmark user -> banking_db | Denied (no CONNECT privilege) |
| Benchmark user -> banking_test_db | Denied (no CONNECT privilege) |
| Test user -> banking_benchmark_db | Denied (no CONNECT privilege) |
| Spring profile `benchmark` startup | BankingBenchmarkPool connected to banking_benchmark_db as banking_benchmark_user |

Passwords were supplied only through environment variables and were
never printed.

---

## Phase 11 - CORE-05.2 Transaction Simulator

Date: 2026-12-04

### Implemented (package simulator)

- WorkloadConfig (record): seed, request count, deposit, withdrawal
  and transfer weights, invalid, duplicate and unknown-account rates,
  and the amount range. Validated on construction.
  - defaults(): 30/30/40 mix, 2% invalid, 2% duplicate, 1% unknown
    account, amounts 1.00 to 5000.00.
- TransactionSimulator: pure, deterministic generator. It uses one
  java.util.Random created from the seed, with no database access and
  no shared state. The same config, accounts and ID prefix always give
  the same requests.
  - Invalid variants: negative, zero, three-decimal and non-numeric
    amounts; unknown type; unknown channel; same-account transfer;
    missing account; missing transaction ID.
  - Duplicates repeat an earlier valid request exactly (same ID and
    details).
- RequestKind and SimulatedWorkload record what each request was
  generated to exercise, with per-kind counts.

### Tests Added

TransactionSimulatorTest (8, no database):
- Same seed gives identical requests; different seeds give different
  requests.
- 50,000 requests: IDs are unique except for DUPLICATE kinds.
- Every INVALID request is rejected by the real validator, and every
  other request passes it (20,000 checked).
- Mix within tolerance: invalid 2%, duplicate 2%, 30/30/40 split.
- Amounts within range with exactly 2 decimals; weight edge case;
  configuration validation.

SimulatedWorkloadIntegrationTest (1, test database):
- 1,500 simulated requests through 8 workers. Accounts: 8 in total,
  2 of them inactive.
- Money conservation: final total = initial + successful deposits -
  successful withdrawals.
- No negative balances, inactive accounts unchanged, and no
  PROCESSING rows left behind.
- Observed outcome mix in one run (log event counts):
  - 940 SUCCESS
  - 35 INSUFFICIENT_BALANCE
  - 433 ACCOUNT_INACTIVE
  - 29 ACCOUNT_NOT_FOUND
  - 42 REJECTED log lines (validation rejections plus in-progress
    duplicate rejections)
  - 53 DUPLICATE_TRANSACTION events
- The ACCOUNT_INACTIVE count is high by design: 2 of 8 accounts are
  inactive, and transfers involve two accounts.

### Verified Results

- mvn test: 204 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 11.308 seconds. BUILD SUCCESS.
- All five test database tables: 0 rows after the run.

### Next Milestone

CORE-05.3 - Benchmark runner against banking_benchmark_db:
- Reset before each run.
- 50,000+ requests with 1, 5, 10 and 20 workers.
- Record total time, TPS and status counts.

---

## Phase 11 - CORE-05.3 Benchmark Runner

Date: 2026-12-04

### Implemented (package benchmark, all @Profile("benchmark"))

- BenchmarkDataManager:
  - TRUNCATE and reseed: one customer per 10 accounts, the first N
    accounts INACTIVE, every account at the same starting balance.
  - Refuses unless current_database() = banking_benchmark_db.
- BenchmarkRunner, for each worker count:
  1. Reset the database.
  2. Generate the same seeded workload, outside the timer.
  3. Time from the first submit until all requests complete.
  4. Run the correctness checks.
  - An untimed warm-up run happens first.
- BenchmarkResult: response counts, database counts, TPS, and
  correct(). correct() requires money conservation, no negative
  balances, no PROCESSING rows, one response per request and no
  execution errors.
- BenchmarkReportWriter: Markdown report with environment, workload,
  results and correctness tables.
- BenchmarkCommand: CommandLineRunner. It is active only in the
  benchmark profile with --benchmark.run=true. It writes
  benchmark-results/benchmark-<timestamp>.md and fails the session if
  any run is incorrect.
- application-benchmark.properties:
  - benchmark.* settings (50,000 requests; 1, 5, 10 and 20 workers;
    1,000 accounts with 20 inactive; 100,000.00 starting balance;
    2,000 warm-up requests).
  - Service logging set to ERROR, so synchronized console logging does
    not distort timing. All outcomes remain in the database tables.

### Tests Added

- BenchmarkReportWriterTest (4, unit): TPS formatting, correctness
  flags, file writing and settings validation.
- BenchmarkResetGuardTest (2, test database): the reset refuses
  banking_test_db with no data changed, and no benchmark beans exist
  outside the benchmark profile.
- BenchmarkRunnerIntegrationTest (3, benchmark database): runs only
  when BANKING_BENCHMARK_DB_PASSWORD is set, otherwise it is reported
  as skipped.
  - Connection identity check.
  - Small run: correct, with all outcome types present.
  - Database rows = requests - duplicates.
  - Identical state after reset.

### First Small Measurements (integration test, not the official benchmark)

Settings: 2,000 requests, 50 accounts, no warm-up.

| Workers | Time | TPS |
|---:|---:|---:|
| 1 | 3.667 s | 545.4 |
| 4 | 1.209 s | 1654.0 |
| 4 | 1.058 s | 1890.2 |

All three runs passed correctness. These figures are only a sanity
check; the official results come from the 50,000-request session.

### Verified Results

- mvn test: 213 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 16.756 seconds. BUILD SUCCESS.
- Test database: 0 rows in all five tables after the run.

### Next

Run the official benchmark session (developer approval required):

    mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark" "-Dspring-boot.run.arguments=--benchmark.run=true"

---

## Phase 11 - Official Benchmark Session

Date: 2026-12-04

- Report: benchmark-results/benchmark-20261204-222437.md
- Analysis: docs/PERFORMANCE_ANALYSIS.md

| Workers | Time (s) | TPS | Correct |
|---:|---:|---:|:---:|
| 1 | 78.23 | 639.2 | yes |
| 5 | 23.11 | 2163.3 | yes |
| 10 | 15.97 | 3130.7 | yes |
| 20 | 14.68 | 3405.9 | yes |

- 50,000 requests per run, with the same seed and the same starting
  state.
- All four runs passed: money conservation (identical final total
  99,205,535.11), 0 negative balances, 0 PROCESSING rows and
  0 execution errors.
- Throughput plateaus between 10 and 20 workers (+9%). Explanations
  are in PERFORMANCE_ANALYSIS.md section 6; some are marked as
  hypotheses pending wait-event measurement.
- Requirement met: at least 50,000 simulated transactions per run
  with 1, 5, 10 and 20 workers.

---

## Phase 12 - CORE-06 SQL Reports and EXPLAIN ANALYZE

Date: 2026-12-04

### Implemented

database/reports.sql contains the five mandatory reports.
- It is read-only and parameterized with psql variables:
  min_transactions, customer_id, from_date, to_date.
- explain_prefix switches the same file to EXPLAIN (ANALYZE, BUFFERS)
  output.

| Requirement | Report |
|---|---|
| SQL-06 | Top 10 accounts by successful transaction count, then amount |
| SQL-07 | Failures grouped by error category and status, with percentage |
| SQL-08 | Daily SUCCESS amount and count by transaction type, in a date range |
| SQL-09 | Accounts with strictly more than N successful transactions |
| SQL-10 | Customer history: SUCCESS, FAILED and REJECTED, with direction |

Finding: FAILED and REJECTED rows have NULL account IDs, because the
financial transaction rolled back (ADR-019). Report 10 therefore also
matches those rows by requested account number, so the history is
complete.

### Tests Added

ReportQueriesIntegrationTest (8, test database):
- Runs the exact report blocks extracted from reports.sql.
- Uses data created through the processing service.
- Checks every figure against hand calculations.

One expectation in my own test was wrong at first: Report 4 breaks
ties by account number, not by amount. The test was corrected to the
documented ordering. The query was not changed.

### Executed on banking_benchmark_db (49,017 transactions)

- All five reports ran successfully.
  - Output: benchmark-results/reports-20261204.txt
- Cross-checks matched the benchmark exactly:
  - The money total reconstructs to 99,205,535.11.
  - The row counts add up to 49,017.
- EXPLAIN (ANALYZE, BUFFERS) was run for all five reports, plus a
  narrow-range Report 3.
  - Output: benchmark-results/explain-20261204.txt
  - Analysis: PERFORMANCE_ANALYSIS.md, section 9.

| Report | Execution time |
|---|---:|
| 1 | 142.2 ms |
| 2 | 7.9 ms |
| 3 | 34.7 ms (narrow range: 0.062 ms, index scan) |
| 4 | 59.9 ms |
| 5 | 23.1 ms |

- Index-use findings:
  - Report 5 uses the customer, source and destination indexes.
  - Report 3 switches to idx_transactions_created_at when the range
    is selective.
- Proposed (not applied): partial indexes on the requested account
  number columns, for Report 5's failed-attempt branches.

---

## Phase 13 - Final Deliverables

Date: 2026-12-04

### Logging Review Against Assignment Section 6.4 (ADR-023)

A review found three gaps:
- SUCCESS lines had no account field.
- FAILED lines printed the full account number and the balance (via
  the exception message).
- The DEBUG level was not used.

With the developer's approval:
- Added util/LogMasking (last four characters only; control
  characters replaced).
- Every completion and duplicate line now has masked source and
  destination accounts, type, channel, amount, status, errorCategory
  and durationMs.
- The FAILED reason is no longer logged. It is still stored in
  failed_transactions.
- Added a DEBUG line, event=ACCOUNT_LOCKED, with the lock wait time.

Tests:
- LogMaskingTest (5).
- TransactionLoggingIntegrationTest (5): captures the real log
  output and asserts the fields, the levels, a worker thread name,
  and that the full account number and balance never appear.
- Mutation check: putting the reason back into the FAILED log made
  the test fail. The original was restored from a backup, and the
  SHA-1 hash was verified.

Test-order defect found and fixed:
- TransactionLoggingIntegrationTest passed alone but failed in the
  full suite.
- Cause: BenchmarkRunnerIntegrationTest runs first. Its benchmark
  profile sets the service logger to ERROR, and Logback levels are
  JVM-wide, so the cached test context kept that level.
- Reproduced with only those two classes.
- Fix: the logging test sets the level it needs (INFO) and restores
  the previous level afterwards.

### Sample Logs

- samples/logs/transaction-processing.log: 705 verbatim lines from a
  real 300-request, 4-worker run at DEBUG level.
- samples/logs/README.md: the command, the extraction filter, counts
  that reconcile with the run's responses, and the field mapping to
  section 6.4.
- Spring startup lines were excluded, because they contain local
  machine paths.

### Documentation

- docs/DESIGN_NOTE.md: transaction boundaries, locking, idempotency,
  index choices, status mapping, logging and limitations. Every test
  it cites was checked to exist.
- docs/ARCHITECTURE_DIAGRAM.md: Mermaid component, sequence and
  environment diagrams.
- README.md was rewritten from the initialization-stage version.
  - Kept: overview, objectives, stack, development environment,
    developer and disclaimer.
  - Added: results, documentation index, structure, assumptions,
    setup, and run instructions.
- RISK-007 is accepted as a documented limitation (developer
  decision). Reasoning: a PROCESSING row never has balance changes.

### Verified Results

- mvn test: 231 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 18.753 seconds. BUILD SUCCESS.
- Test database: 0 rows in all five tables after the run.
- The README quick demonstration command was executed exactly as
  written:
  - 300 requests, 4 workers, 795.9 TPS;
  - 200 success, 98 failed, 2 rejected, 9 duplicates;
  - 0 errors; correct=true.

### Not Verified

The Mermaid diagrams were written by hand and have not been rendered
locally. GitHub renders Mermaid when the repository is viewed.

---

## Phase 14 - Migration 001: Requested Account Partial Indexes

Date: 2026-12-04

The developer approved applying the partial indexes proposed in
Phase 12.

### Implemented

- database/migrations/001_requested_account_indexes.sql:
  - CREATE INDEX IF NOT EXISTS for both indexes, then ANALYZE.
  - Run by the developer as postgres on banking_db, banking_test_db
    and banking_benchmark_db. All three reported CREATE INDEX twice,
    then COMMIT.
- schema.sql contains the same two indexes for new setups.
- SchemaIndexTest (1) checks that both indexes exist with the
  partial predicate.
  - Before the migration it failed: "idx_transactions_requested_source
    is missing".
  - After the migration it passed.

### Measured

Report 5 on identical data (49,017 transactions, customer_id=1021,
659 rows), median of 5 runs:

| | Report 5 |
|---|---:|
| Before | 18.5 ms |
| After | 5.6 ms |

- The two failed-row branches changed from scans of about 17,000 to
  20,000 rows to index scans returning 1 to 2 rows per account.
- Evidence: benchmark-results/explain-index-20261204.txt.

Benchmark without the indexes (225205) and with them (230451):

| Workers | Change |
|---:|---:|
| 1 | -2.0% |
| 5 | -0.6% |
| 10 | -5.5% |
| 20 | +0.2% |

- This is within the 10.6% run-to-run variation seen without any
  change. The write cost was not measurable at this scale.
- All runs passed every correctness check.

### Verified Results

- mvn test: 232 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 19.683 seconds. BUILD SUCCESS.
- Test database: 0 rows in all five tables after the run.

### Note

The benchmark database now holds the data of the latest session
(230451). The earlier report and plan outputs
(reports-20261204.txt, explain-20261204.txt) were taken on the
222437 session's data. Those files are kept unchanged as historical
evidence.

---

## Phase 15 - RISK-005: Completion Timestamps

Date: 2026-12-04

### Problem, Demonstrated Before the Fix

In PostgreSQL, CURRENT_TIMESTAMP returns the start time of the
current transaction.
- T2 begins with its first statement, the non-locking account
  lookup.
- If T2 then waits for a row lock, the processed_at and
  accounts.updated_at values written afterwards still show the time
  before the wait.

CompletionTimestampTest (new):
- Another connection holds the account row lock for 600 ms while a
  deposit waits for it.
- The test asserts that processed_at - created_at and
  accounts.updated_at - created_at are each at least 500 ms.

On the unchanged code the test failed:

    processed_at must be after the lock wait; gap was 4.505 ms

### Fix

CURRENT_TIMESTAMP was replaced with clock_timestamp() (the actual
statement time) in three places:
- TransactionRepository.updateFinalStatus: processed_at.
- TransactionRepository.insertRejectedTransaction: processed_at.
- AccountRepository.updateBalance: updated_at. It had the same flaw
  and was found during this fix.

created_at keeps the column default, CURRENT_TIMESTAMP. It is
written by the single-statement claim transaction (T1), where the
start time and the write time are the same.

### Verified Results

- CompletionTimestampTest passes after the fix.
- mvn test: 233 tests, 0 failures, 0 errors, 0 skipped.
- Build duration: 17.342 seconds. BUILD SUCCESS.
- Test database: 0 rows in all five tables after the run.

Not re-benchmarked: the change only replaces one timestamp function
with another in three UPDATE or INSERT statements.

---

## Phase 16 - Clean-Clone Setup Verification (AC-05)

Date: 2026-12-04

Purpose: confirm that the project can be set up and tested by
following README.md, with nothing missing from version control.

### Steps and Results

1. Fresh clone of commit 04953ce into a temporary folder.
   - mvn test against the existing test database: 233 tests,
     0 failures, 0 skipped.
2. banking_test_db recreated with README step 2, using the cloned
   database/ files. A guarded psql script, run by the developer as
   postgres:
   - It first confirmed that it was connected to banking_test_db and
     that all five tables had 0 rows; otherwise it would stop without
     dropping anything.
   - The first attempt was blocked because two pgAdmin sessions were
     connected. The developer disconnected them; nothing had been
     dropped.
   - DROP DATABASE, then CREATE DATABASE.
   - schema.sql created 5 tables and 10 indexes, including both
     requested-account partial indexes, then COMMIT.
   - permissions.sql reported "Test database permissions configured."
3. Permission checks on the new database:
   - banking_benchmark_user: "permission denied for database
     banking_test_db".
   - banking_test_user: INSERT and DELETE allowed, TRUNCATE not
     allowed, not a superuser.
4. mvn test from the fresh clone against the new database:
   - 233 tests, 0 failures, 0 errors, 0 skipped.
   - Build duration: 15.983 seconds. BUILD SUCCESS.
   - All five tables had 0 rows after the run.

### Not Covered

- README step 1 (CREATE ROLE and \password) was not re-executed,
  because the three roles already exist.
- banking_db and banking_benchmark_db were not recreated.

### Outcome

AC-05 (setup and demonstration from the README) is supported by:
- a clean-clone build;
- a schema created from scratch by the README steps;
- the README quick demonstration command, executed as written in
  Phase 13.

---

## Phase 17 - Presentation UI (ADR-024)

Date: 2026-12-05

Reason: reviewers prefer a UI for the presentation.

### What Was Built

Backend (package com.banking.transaction.web, ui profile only):
- ApiController: JSON API under /api.
  - GET summary, accounts, transactions, reports.
  - POST transactions, demo/simulation, demo/concurrent-withdrawals.
- DashboardQueries: read-only queries for cards and tables.
- ReportQueries: runs the five reports from database/reports.sql.
- UiOperations: manual transaction, simulation and concurrency demo,
  under one lock (HTTP 409 when busy).
- ApiExceptionHandler: 400, 409 or 500 with a short message only.
- JsonConfig: money serialized as an exact decimal string.
- application-ui.properties:
  - web server enabled;
  - bound to 127.0.0.1 on port 8090;
  - error details hidden.
- application.properties: profile group ui -> benchmark.

Frontend (src/main/resources/static, no libraries):
- Dashboard: summary cards, integrity status, latest transactions.
- New Transaction: form; the result explains SUCCESS, FAILED,
  REJECTED and duplicate replay, and shows the new balances.
- Concurrency Demo: 10,000 balance; withdrawals of 7,000 and 5,000
  released together on two worker threads behind a start gate.
- Simulation: reset and run with a chosen request and worker count;
  TPS, counts, correctness checks, and a table comparing the runs in
  the session.
- Accounts and Transactions: search, filters, click-through.
- Reports: the five mandatory reports with their parameters.

### Tests

New tests (14):
- ApiControllerTest (7): request mapping, trimming of fields, money
  as string, 400, 409, hidden 500 details, report list and
  parameters.
- ReportQueriesTest (3): all reports load without psql syntax;
  parameter validation, including an injection attempt.
- UiIntegrationTest (4, banking_benchmark_db):
  - the concurrency demo, five times: exactly one success, final
    balance 3,000 or 5,000, two different worker threads;
  - a simulation, then queries and all five reports on real data;
  - a manual withdrawal and its repeat: replayed, the money moved
    once.

mvn test: 247 tests, 0 failures, 0 errors, 0 skipped.
Build duration: 24.542 seconds (final run, after the UI fixes).
BUILD SUCCESS. Test database: 0 rows afterwards.

### Manual Verification

The application was started with the ui profile and checked with:
- curl against every endpoint;
- headless Microsoft Edge screenshots (docs/screenshots/), with
  buttons clicked through the DevTools protocol.

Results:
- Concurrency demo, three runs: exactly one success each time; the
  winner differed between runs.
- Simulation, 3,000 requests with 10 workers: 1,960.8 TPS, all
  checks passed.
- Same transaction ID submitted twice: the second was replayed.
- An invalid amount was REJECTED with INVALID_AMOUNT.

Problems found by the screenshots and fixed:
- Account balances in the transaction result showed
  "[object HTMLElement]": nested arrays were flattened one level
  only.
- In report tables, account_number was aligned as a number, because
  the pattern for numeric columns matched "count" inside
  "account_number".
- Opening a tab by URL hash did not switch the tab, and the
  connection badge stayed at "Connecting".
- "ATM" was displayed as "Atm".
- Port 8080 was already used by a local Apache server, so the default
  port became 8090.

The frontend JavaScript has no automated tests. It was verified
manually as described above.

---

## Phase 17.1 - Simulation: 50,000 Requests and Worker Comparison

Date: 2026-12-05

Reason: the first version of the Simulation tab ran one worker count
at a time, with at most 20,000 requests. The assignment's performance
requirement (50,000 requests, compared at 1, 5, 10 and 20 workers)
was therefore not visible in the UI.

### Changes

- ui.simulation.max-requests raised to 50,000; the form defaults to
  50,000.
- Worker counts are checkboxes (1, 5, 10, 20, all selected by
  default). One click runs the same procedure as the benchmark
  command: a warm-up, then for each worker count a reset to the same
  state and the same seeded workload.
- The simulation runs in the background (UiOperations.startSimulation,
  SimulationJob). POST /api/demo/simulation returns 202 at once; the
  page polls GET /api/demo/simulation every second and shows the
  current phase, a progress bar and each run as it completes. A page
  refresh resumes the display.
- The shared operation lock became a Semaphore, because the
  background thread releases it.
- Results:
  - a bar chart of TPS per worker count (one series, one hue, hover
    tooltip; the table is the accessible view);
  - a table with time, TPS, speedup against the first run, outcome
    counts and checks;
  - a table of the correctness checks per run.

### Tests

- ApiControllerTest (+1): POST returns 202 with the worker list; GET
  returns progress.
- UiIntegrationTest (+2):
  - a background run with workers 4, 1, 4: sorted and de-duplicated;
    other operations get OperationBusyException while it runs; both
    runs correct; the permit is released afterwards;
  - invalid settings are refused (50,001 requests; no, 0 or 21
    workers).
- An assertion was corrected before commit. The first version
  expected identical SUCCESS and REJECTED counts in every run. That
  is not guaranteed (see the result below), so the test now checks
  that every request is answered once and that the duplicate count
  is identical.

mvn test: 250 tests, 0 failures, 0 errors, 0 skipped.
Build duration: 32.246 seconds. BUILD SUCCESS.

### Verified Through the UI

50,000 requests with 1, 5, 10 and 20 workers, started from the UI;
152 seconds in total, including the warm-up.

| Workers | Time | TPS | Success | Failed | Rejected | Checks |
|---:|---:|---:|---:|---:|---:|---|
| 1 | 91.3 s | 547.8 | 47,176 | 1,819 | 1,005 | PASS |
| 5 | 25.1 s | 1,995.6 | 47,175 | 1,819 | 1,006 | PASS |
| 10 | 18.3 s | 2,730.5 | 47,175 | 1,819 | 1,006 | PASS |
| 20 | 15.5 s | 3,218.8 | 47,174 | 1,819 | 1,007 | PASS |

Money conserved in every run: the final total was 99,205,535.11, the
same value as in the earlier benchmark reports.

SUCCESS and REJECTED differ by up to 2 between runs. This is the
designed duplicate handling (Option A, ADR-018/ADR-020): a duplicate
that arrives while its original is still PROCESSING is REJECTED with
DUPLICATE_TRANSACTION instead of replaying SUCCESS. With more workers
this happens slightly more often. SUCCESS + REJECTED is 48,181 in
every run, and the money total is identical.

### Process Note

During verification a previous UI instance was still listening on
port 8090. Stopping the background shell had not stopped the Java
process started by Maven. The new code therefore did not start, and
the first attempt ran against the old code. Both processes were
identified by their command lines and stopped. The run above used
the new code.

---

## Phase 18 - Reviewer Feedback: Validation, Report Filters, Automated Comparison (2026-12-05)

### Feedback Addressed

| Feedback | Change |
|---|---|
| Validation on both frontend and backend | Browser checks in the New Transaction form; the server validator is unchanged and still authoritative (ADR-025) |
| Admin reports with filters (type, customer, account number) | Optional filters in database/reports.sql, validated in ReportQueries, shown in the Reports tab (ADR-025) |
| 1/5/10/20 comparison as a repeatable command or test | WorkerComparisonPerformanceTest, run with `mvn test -Pperformance` (ADR-026) |
| Exception examples: frozen account, KYC pending | No change. AccountInactiveException covers a frozen (inactive) account. KYC is not modelled; it was an example, not a requirement |

### Implementation

- database/reports.sql: variables filter_type, filter_customer and
  filter_account. Empty means no filter, so earlier psql commands
  give the same results.
- ReportQueries: validates and binds the filters; customer_history
  now requires a customer ID (400 instead of an empty result).
- index.html, app.js, app.css:
  - field-level error messages for transaction ID, account numbers
    and amount; a transfer to the same account is caught;
  - "Skip browser checks" option to demonstrate server-side
    rejection;
  - report filters shown per report, and the active filters printed
    above the result;
  - the default customer for reports is one with active accounts.
- pom.xml: surefire excludes the "performance" tag by default; the
  `performance` profile runs only that tag.
- BenchmarkCommand.environment() is shared with the new test.

### Bug Found and Fixed

The first full `mvn test` failed once in
UiIntegrationTest.concurrentWithdrawalsShouldLetExactlyOneSucceed
with a duplicate key on accounts. The concurrency demo built its
account number from the current millisecond, so two demos in the
same millisecond collided. Account numbers now come from a strictly
increasing millisecond counter. The next full run passed.

### Verification

| Check | Result |
|---|---|
| `mvn test` | 256 tests, 0 failures, 0 errors, 0 skipped (31.3 s); the performance test is not included |
| `mvn test -Pperformance` | 1 test, passed, 138.7 s; results in PERFORMANCE_ANALYSIS.md section 12 |
| New report filter tests (ReportQueriesIntegrationTest) | 5 tests with exact expected rows on controlled data |
| psql with filters | Report 3 for one customer, TRANSFER: 376 transactions, 911,997.92, equal to a direct query |
| API with invalid filters | 400 for an unknown type, a missing customer for Report 5, and a non-numeric customer |
| Browser checks (headless Edge) | 14 validation cases gave the expected message; an invalid form sent no request; with checks skipped the server returned REJECTED (Invalid amount) |
| Browser, Reports tab | Filters shown per report; Report 1 with TRANSFER and one customer returned only that customer's accounts |

The browser checks were run once by script; they are not part of the
automated test suite (UI-003). Screenshots new-transaction.png and
reports.png were replaced with the new screens.
## Phase 19 - Reviewer Walkthrough: Admin Panel, Tracking, Frozen/KYC/UPI (2026-12-05)

### Input

The full transcript of the reviewer's walkthrough was compared point
by point with the project. The mapping, including what already
existed, is in REQUIREMENTS_CHECKLIST.md, Phase 19.

### Gaps Found and Closed

| Gap | Change | Record |
|---|---|---|
| No UPI payments | UPI channel; a UPI payment is a TRANSFER with channel UPI, limit 1,00,000.00 | ADR-027 |
| No frozen-account or KYC-pending exception | Status FROZEN, customers.kyc_status, AccountFrozenException, KycPendingException; debits refused, credits allowed | ADR-027, migration 002 |
| UI transactions not traceable in logs (ui profile logged only errors) | UI_TRANSACTION_RECEIVED / UI_TRANSACTION_RESPONSE events, service log raised to INFO for UI operations, log file logs/banking-ui.log | ADR-028 |
| No admin panel as described | Admin tab: six reports with filters, query plan, CSV export; transaction trace; account controls | ADR-029 |
| No report by customer and account | Report 6 with GROUPING SETS subtotals | ADR-029 |
| Browser checked only the input format | Browser also checks account exists, active, frozen, KYC and balance; the result lists every gate | ADR-025 extended |
| "50,000+" treated as exactly 50,000 | UI accepts up to 2,00,000 per run; performance test run with 1,00,000 | PERFORMANCE_ANALYSIS.md, section 13 |

### Database Migration

database/migrations/002_frozen_kyc_upi.sql, run once as postgres in
banking_db, banking_test_db and banking_benchmark_db (by the
developer; the application users cannot alter tables). Verified
afterwards in the test and benchmark databases: kyc_status column
with default VERIFIED, and the three changed constraints present.

### Bug Found and Fixed During Verification

- The first version of the UI trace test read the log file named by
  the test context. Logback is configured once per JVM by the first
  Spring context of the test run, so that file was never written and
  the test found no lines. The integration test now checks the
  captured console output (event order and masked accounts), and the
  new TransactionTraceTest checks reading the file with a temporary
  log file.
- The trace page showed full Logback lines; the event part was cut
  off on screen. Lines are now shortened to time, level, thread,
  class and message.

### Verification

| Check | Result |
|---|---|
| `mvn test` | 281 tests, 0 failures, 0 errors, 0 skipped |
| `mvn test -Pperformance "-Dbenchmark.requests=100000"` | 1 test passed in 271.1 s; 622.4 / 2,256.9 / 3,090.9 / 3,609.2 TPS with 1 / 5 / 10 / 20 workers; every run correct |
| Browser (headless Edge, script), New Transaction | Unknown account, wrong case, insufficient balance, frozen debit and pending KYC blocked in the browser with no request sent; frozen credit allowed; UPI above 1,00,000.00 blocked; with browser checks skipped the server returned FAILED, ACCOUNT_FROZEN; a UPI payment of 1,500.00 succeeded and was stored as TRANSFER, channel UPI |
| Browser, Admin > Transaction trace | Six lifecycle steps, transactions / audit / failure / account rows, and the four log lines UI_TRANSACTION_RECEIVED, TRANSACTION_CLAIM, TRANSACTION_COMPLETED, UI_TRANSACTION_RESPONSE with masked accounts |
| Browser, Admin > Reports | Six report cards; Query plan for Report 2 (execution 16.7 ms); Report 6 for one customer: 32 rows with customer total and grand total; CSV export with header and quoted values |
| Browser, Admin > Account controls | Freeze and KYC pending shown as FROZEN and PENDING; changes logged as ADMIN_ACCOUNT_STATUS_CHANGED and ADMIN_KYC_STATUS_CHANGED; account restored to ACTIVE and VERIFIED afterwards |

The browser checks were run once by script; they are not part of the
automated test suite (UI-003). Screenshots: new-transaction.png and
reports.png replaced; admin-trace.png and admin-controls.png added.

### Phase 19 Update: Query Plan Button Removed

The Admin "Query plan" button, its API endpoint and its controller
test were removed (ADR-029 addendum). The REQUIREMENTS_CHECKLIST and
DEVELOPMENT_PROGRESS rows above that mention it describe the state
before this change; EXPLAIN ANALYZE evidence is now through psql only.
Test total after this change: 280 tests in `mvn test`, 0 failures,
0 skipped (the controller test of the removed endpoint was removed).

### FIX: Unknown API URLs Answered 500

Found while checking the removed endpoint: any unknown URL, for
example the old /api/reports/{name}/plan, returned 500 "Unexpected
server error", because the catch-all handler also caught Spring's
NoResourceFoundException. ApiExceptionHandler now answers 404
"Not found" for it (ApiControllerTest.shouldAnswerNotFoundForUnknownUrl).
Test total: 281 tests in `mvn test`, 0 failures, 0 skipped.
