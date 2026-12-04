
# Known Issues and Limitations

## 1. Purpose

This document tracks known bugs, technical blockers,
unresolved questions, temporary limitations, and
verification requirements throughout project development.

No issue should be marked as resolved without appropriate
verification evidence.

## 2. Issue Status Definitions

| Status | Meaning |
|---|---|
| OPEN | Issue identified but not resolved |
| INVESTIGATING | Root cause investigation in progress |
| BLOCKED | Issue prevents further development |
| FIX_IN_PROGRESS | Corrective changes are being implemented |
| VERIFICATION_PENDING | Fix implemented but not yet verified |
| RESOLVED | Fix successfully verified |
| DEFERRED | Non-critical issue postponed with justification |

## 3. Severity Definitions

| Severity | Meaning |
|---|---|
| CRITICAL | Financial correctness or data integrity risk |
| HIGH | Mandatory functionality or major workflow blocked |
| MEDIUM | Non-critical functionality or reliability issue |
| LOW | Minor usability or documentation issue |

## 4. Active Issues

No active development blockers have been reported.

No application bugs can currently be assessed because
application implementation has not started.

## 5. Known Environment Limitations

### LIM-001: Docker Unavailable

- Category: Development environment
- Severity: LOW
- Status: DEFERRED
- Description: Docker is not installed on the development laptop.
- Impact: Testcontainers-based database testing is unavailable.
- Alternative: Use a dedicated local PostgreSQL test database.
- Planned database: banking_test_db
- Blocking mandatory requirements: No
- Reference: ADR-014

### LIM-002: Spring Boot Version Selection Pending

- Category: Dependency configuration
- Severity: LOW
- Status: OPEN
- Description: The exact Spring Boot version has not yet
  been selected.
- Resolution plan: Select a compatible stable version
  during Java application foundation setup.
- Verification: Successful Maven build and JUnit 5
  compatibility verification.

### LIM-003: Application Implementation Pending

- Category: Development progress
- Status: NOT_STARTED
- Description: The database schema, Java application,
  banking operations, and concurrent processing components
  have not yet been implemented.
- Resolution plan: Follow the approved development roadmap.
- Note: This is a planned development state, not a defect.

## 6. Pending Verification

| Verification | Status |
|---|---|
| Initial Git commit | Pending |
| Database schema creation | Pending |
| Application database connectivity | Pending |
| Java application compilation | Pending |
| Deposit correctness | Pending |
| Withdrawal correctness | Pending |
| Transfer atomicity | Pending |
| Concurrent withdrawal safety | Pending |
| Duplicate transaction protection | Pending |
| Transfer rollback | Pending |
| Structured logging | Pending |
| Audit and failure persistence | Pending |
| Automated testing | Pending |
| Mandatory SQL reports | Pending |
| SQL query optimization | Pending |
| Performance benchmarking | Pending |
| README reproducibility | Pending |

## 7. Issue Register

| ID | Description | Severity | Status | Evidence |
|---|---|---|---|---|
| None | No active bugs reported | N/A | N/A | N/A |

## 8. Resolved Issues

No resolved application issues have been recorded yet.

## 9. Issue Reporting Template

### Issue ID: ISSUE-XXX

- Date:
- Phase:
- Current step:
- Component:
- Severity:
- Status:
- Description:
- Expected behaviour:
- Actual behaviour:
- Error message:
- Steps to reproduce:
- Root cause:
- Proposed solution:
- Files affected:
- Verification method:
- Actual verification result:
- Git checkpoint:

## 10. Debugging Guidelines

- Collect actual error messages and relevant evidence.
- Investigate the root cause before changing code.
- Resolve the current blocker before continuing development.
- Preserve existing working functionality.
- Never remove important database integrity constraints
  merely to bypass errors.
- Never delete failing tests to hide defects.
- Never fabricate successful execution results.
- Never expose passwords, credentials, or sensitive data.
- Verify every corrective action before closing an issue.

## 11. Last Updated

Date: 2026-12-03

Phase: 06 - Repository Initialization

Current status: No active development blockers.
---

## Phase 07 - Database Development Issues and Limitations

### Current Database Status

- Development database setup: Verified
- Testing database setup: Verified
- Database connectivity: Verified
- Database constraints: Verified
- Database isolation: Verified
- No known blocking database errors reported.

### Pending Verification

#### Reusable Permissions Script

- File: database/permissions.sql
- Status: Execution verification pending.
- Permissions were manually configured and verified.
- The reusable script must also be tested.

#### Java Database Connectivity

- Status: Pending
- JDBC connectivity and connection pooling will be
  implemented during Java project development.

#### Transaction Concurrency

- Status: Pending
- Row-level locking has not yet been implemented.
- Concurrent withdrawal correctness has not yet been tested.
- Deadlock prevention must be verified.

#### Application-Level Idempotency

- Status: Pending
- Database uniqueness constraint is implemented.
- Duplicate request handling must be implemented in Java.

#### Database Performance

- Status: Pending
- Database indexes have been created.
- Index effectiveness has not yet been benchmarked.
- EXPLAIN ANALYZE verification is pending.

#### Automated Test Fixtures

- Status: Pending
- Test database is configured and initially empty.
- Automated fixture creation and cleanup must be implemented.
- Cleanup must verify the target database before deleting data.

### Security Precautions

- Never commit database passwords to Git.
- Never use the postgres administrator account in the application.
- Never execute automated cleanup against banking_db.
- Never load development seed data into banking_test_db.

### Deferred Items

- Docker-based database setup.
- Testcontainers integration.
- Optional REST API and frontend.

These items must not delay mandatory assignment requirements.
---

## Phase 08 - Java Foundation Issues and Resolutions

### Issue 01 - XML Declaration Parsing Error

Status: RESOLVED

Error:
Non-parseable POM.
Processing instruction cannot have PITarget with reserved XML name.

Cause:
An empty line appeared before the XML declaration in pom.xml.

Resolution:
Removed the leading blank line so that the XML declaration
starts on the first line.

Verification:
mvn validate - BUILD SUCCESS.

### Issue 02 - Java Package Structure

Status: RESOLVED

Problem:
DatabaseConnectionChecker.java was initially created
inside the base package instead of the config package.

Resolution:
Moved the class into the config directory and corrected
the package declaration to com.banking.transaction.config.

Verification:
Application compilation and database connectivity passed.

### Issue 03 - Maven Clean Failure on Windows

Status: RESOLVED

Error:
Failed to clean project.
Failed to delete target/classes and target/generated-sources.

Environment:
Windows 11 with the project stored inside OneDrive Desktop.

Troubleshooting attempts:
- Retried Maven clean.
- Inspected Windows Resource Monitor.
- Paused OneDrive synchronization.
- Restarted Java Language Server.
- Closed VS Code.
- Executed Maven outside VS Code.
- Restarted Windows.
- Inspected filesystem attributes.

Finding:
Generated target directories had ReadOnly attributes.
ReparsePoint attributes were also present.

Successful resolution:

    attrib -R ".\target\*" /S /D
    attrib -R ".\target"
    mvn clean

Verification:
- Maven clean: BUILD SUCCESS
- Maven package: BUILD SUCCESS
- JUnit tests: 3 passed
- Executable JAR generated and executed successfully.

Precaution:
Apply these attribute changes only to the Maven-generated
target directory.

The reason the ReadOnly attributes were originally applied
has not been conclusively established.

If the issue repeatedly occurs, consider relocating the
project outside the OneDrive-managed directory.

### Issue 04 - Mockito Dynamic Agent Loading Warning

Status: OPEN - NON-BLOCKING

Description:
Mockito dynamically attaches a Java agent during testing.
The JVM warns that future Java releases may restrict this.

Current impact:
None. All three foundation tests passed on Java 21.

Future action:
Review explicit Mockito Java agent configuration if required.

### Operational Limitation - Environment Variables

Database password environment variables are scoped to the
current PowerShell process and its child processes.

They must be configured again when opening a new terminal
session if they are not already available.

Never hardcode or commit actual database passwords.

### Previous Issue Resolution

The Phase 07 permissions.sql verification is resolved.
The script successfully executed in both databases.

### Pending Implementation

- Data models and repository layer.
- Banking transaction processing.
- Transaction management and row-level locking.
- Application-level idempotency.
- Multi-threaded execution.
- Structured transaction logging.
- Financial correctness and concurrency testing.
- SQL reports and performance benchmarking.

### Current Blocking Issues

None reported.

The Java application foundation, PostgreSQL connectivity,
JUnit tests and executable JAR have been verified.
---

## Phase 09 - Data Models and Repository Issues

### Issue 01 - FailedTransaction Compilation Error

Status: RESOLVED

Error:
Cannot access com.banking.transaction.model.FailedTransaction.
Source file does not contain the expected class.
Six compilation errors were reported.

Cause:
FailedTransaction.java was not saved before running Maven.

Resolution:
Saved the Java source file using Ctrl + S.
Executed mvn compile again.

Verification:
- Java source files compiled: 19
- Compilation duration: 2.428 seconds
- Maven result: BUILD SUCCESS

Prevention:
Save all modified source files before executing
Maven compilation or testing commands.

### Issue 02 - Mockito Dynamic Agent Loading Warning

Status: OPEN - NON-BLOCKING

Description:
Mockito continues to display dynamic Java agent
loading warnings during automated testing.

Current impact:
No test failures caused by these warnings.

Verification:
All 32 automated tests passed on Java 21.

### Current Repository Limitations

- Repository classes currently support read operations only.
- Account balance updates are not implemented.
- Transaction insertion and status updates are pending.
- Audit and failure record insertion are pending.
- Pessimistic row-level locking is not implemented.
- Application-level idempotency is not implemented.

These are planned implementation tasks, not defects
in the existing repository retrieval functionality.

### Testing Limitations

- Repository tests use synthetic test fixtures.
- Actual financial transaction processing is not yet tested.
- Concurrent withdrawal correctness remains unverified.
- Transaction atomicity and deadlock prevention
  remain unverified.

### Verified Regression Results

- Total tests: 32
- Passed: 32
- Failures: 0
- Errors: 0
- Skipped: 0
- Regression build duration: 5.514 seconds
- Maven result: BUILD SUCCESS

### Verified Database Safety

- Automatic test fixture rollback: Passed
- All five test database tables: Empty
- Development database customers: 4
- Development database accounts: 5
- Development database total balance: INR 55000.00
- Development transaction, audit and failure counts: 0

### Current Blocking Issues

None reported.

### Next Implementation Phase

Phase 10 - Core Transaction Processing

Financial correctness must remain the highest priority.
---

## Phase 10 - Takeover Review Findings (2026-12-04)

None of these break the current 100 passing tests. They are
design risks that the Transaction Service Layer (CORE-04)
must address before financial correctness can be claimed.

### RISK-001 - Duplicate Insert Aborts the Database Transaction

- Severity: HIGH
- Status: OPEN
- Component: TransactionRepository.insertProcessingTransaction
- Description: Uses a plain INSERT. A duplicate transaction_id
  raises DuplicateKeyException, and PostgreSQL then aborts the
  whole surrounding transaction.
- Proposed solution: Claim the ID with
  INSERT ... ON CONFLICT (transaction_id) DO NOTHING RETURNING id
  in its own short transaction. On conflict, load the existing
  row and apply the replay policy (ADR-010).

### RISK-002 - Replay Comparison Cannot Use Stored Raw Fields

- Severity: MEDIUM
- Status: OPEN
- Description: Stored requested_* fields are sanitized (NUL
  replaced) and truncated, so they cannot reliably prove that a
  repeated request is identical.
- Proposed solution: Compare validated fields (type, account IDs,
  amount, channel) or store a request fingerprint.

### RISK-003 - Insufficient Balance Status Mapping

- Severity: MEDIUM
- Status: RESOLVED - Decision confirmed on 2026-12-04
- Description: The master guide (section 2.2) and PROJECT_CONTEXT.md
  section 11 treat FAILED as technical-only. The established project
  design classifies insufficient balance as FAILED.
- Resolution: Keep the existing classification. Input validation
  errors are REJECTED. Valid requests that cannot complete
  because of business rules or execution conditions are FAILED.
  Insufficient balance is FAILED with INSUFFICIENT_BALANCE.
  The official assignment does not specify otherwise.
  See ADR-018.
- Verification: Enforced by service-layer tests in CORE-04.

### RISK-004 - Failure Records Lost on Rollback

- Severity: MEDIUM
- Status: OPEN
- Description: failed_transactions references transactions(id).
  If the PROCESSING row and the failure row are written inside
  the rolled-back business transaction, both disappear.
- Proposed solution: Commit the PROCESSING claim first. Record
  the final status, audit and failure rows in a separate
  transaction after a business rollback.

### RISK-005 - processed_at Records Transaction Start Time

- Severity: LOW
- Status: OPEN
- Description: In PostgreSQL, CURRENT_TIMESTAMP returns the start
  time of the current transaction, not the completion time.
- Proposed solution: Use clock_timestamp() for processed_at if
  accurate completion timing is needed for reports.

### RISK-006 - Unbounded requested_amount Storage

- Severity: LOW
- Status: OPEN
- Description: requested_amount is TEXT and the raw value is not
  length-limited before insertion.
- Proposed solution: Truncate it with the same safeText policy.

### DOC-001 - Stale Document Headers

- Severity: LOW
- Status: OPEN
- Description: Several document headers still show Phase 06.
  History is preserved; the latest state is in the appended
  phase sections.

### Current Blocking Issues

None. Regression: 100/100 passed. Test database empty after run.

---

## Phase 10 - CORE-04.1 Issue Updates (2026-12-04)

### RISK-001 - Duplicate Insert Aborts the Database Transaction

- Status: RESOLVED for validated requests.
- Resolution: claimTransactionId uses ON CONFLICT DO NOTHING in a
  separate committed transaction (TransactionClaimService).
- Verification: TransactionClaimServiceTest. Under 10-thread
  concurrency, exactly one claim succeeds, repeated 5 times.
- Remaining: insertProcessingTransaction (a plain INSERT) is still
  used for requests that fail validation. Its duplicate handling
  must be addressed in CORE-04.5 (rejection persistence).

### RISK-002 - Replay Comparison Cannot Use Stored Raw Fields

- Status: RESOLVED.
- Resolution: The claim stores validated, normalized values.
  Duplicates are compared on type, account numbers, amount
  (compareTo) and channel. A fingerprint column is not needed.
- Verification: Conflict tests for amount, channel and
  type/accounts, plus a normalized-equivalence test.

### Current Blocking Issues

None. Regression: 114/114 passed. Test database empty after run.

---

## Phase 10 - CORE-04.2 Issue Updates (2026-12-04)

### RISK-004 - Failure Records Lost on Rollback

- Status: RESOLVED.
- Resolution: The claim commits first. After the financial
  transaction rolls back, the FAILED status, failure row and audit
  row are written in a separate transaction.
- Verification: DepositProcessingTest. The failure and audit rows
  exist after ACCOUNT_NOT_FOUND, ACCOUNT_INACTIVE and
  BALANCE_LIMIT_EXCEEDED.

### RISK-007 - Orphan PROCESSING Rows

- Severity: MEDIUM
- Status: OPEN
- Description: A row can stay PROCESSING in three cases:
  - Recording the failure outcome itself fails.
  - The process stops between the claim and completion.
  - The connection is lost during commit (uncertain outcome).
- Current behaviour:
  - Financial work is never partially applied.
  - The failure is logged as FAILURE_RECORDING_ERROR.
  - A retry with the same ID receives REJECTED /
    DUPLICATE_TRANSACTION (in progress).
- Proposed solution: A reconciliation step that inspects stale
  PROCESSING rows and the related account state before resolving
  them. Document it in DESIGN_NOTE.md as a known limitation if it
  is not implemented.

### Current Blocking Issues

None. Regression: 128/128 passed. Test database empty after run.

---

## Phase 10 - CORE-04.5 Issue Updates (2026-12-04)

### RISK-001 - Duplicate Insert Aborts the Database Transaction

- Status: RESOLVED.
- Valid requests claim their ID with ON CONFLICT DO NOTHING
  (CORE-04.1).
- Invalid requests store a NULL transaction_id (ADR-020), so they
  can never violate the UNIQUE constraint.
- Verification: RejectionProcessingTest.
  shouldRejectInvalidRequestReusingCommittedIdSafely.

### RISK-006 - Unbounded requested_amount Storage

- Status: RESOLVED for the service path.
- insertRejectedTransaction limits requested_amount to 100
  characters.
- Verification: RejectionProcessingTest.
  shouldPersistHostileRawFieldsSafely.
- Note: The older insertProcessingTransaction method is no longer
  used by production code; only repository tests use it. It may be
  removed during final cleanup.

### LOW - Balance Values in Failure Reasons

- Status: OPEN - ACCEPTED for synthetic data.
- InsufficientBalanceException messages include the available
  balance. These messages are written to logs and failure_reason.
- Production systems usually avoid logging balances. This is
  acceptable here because all data is synthetic.

### Current Blocking Issues

None. Regression: 186/186 passed. Test database empty after run.

---

## Phase 13 - Final Deliverables Issue Updates (2026-12-04)

### RISK-007 - Orphan PROCESSING Rows

- Status: ACCEPTED - documented limitation (developer decision,
  2026-12-04). Automatic reconciliation is not implemented.
- Why this is safe:
  - Balance updates and the SUCCESS status commit in the same
    transaction (T2).
  - So a row left in PROCESSING never has any balance change.
  - A retry with the same ID receives REJECTED /
    DUPLICATE_TRANSACTION (in progress) and cannot debit twice.
- Observed: 0 PROCESSING rows after every benchmark run and every
  test run.
- Detection query and safe manual resolution: DESIGN_NOTE.md,
  section 8.

### LOW - Balance Values in Failure Reasons

- Status: RESOLVED for logs (ADR-023).
- FAILED log lines no longer contain the reason text. Account numbers
  in logs are masked.
- The full reason, including the balance, remains in
  failed_transactions.reason. That table is in the database, not in
  logs.

### NEW - DuplicateTransactionException Is Not Thrown

- Severity: LOW
- Status: ACCEPTED - by design.
- The class exists, as listed in assignment section 6.4.
- Duplicates are detected without exceptions: ON CONFLICT DO NOTHING
  in the claim transaction. They are returned as results (replayed
  status, or REJECTED / DUPLICATE_TRANSACTION).
- Throwing an exception would add nothing, and an error during the
  claim would abort the transaction (see RISK-001).

### Open Items

| Item | Status |
|---|---|
| RISK-005: processed_at records transaction start time | OPEN, LOW |
| DOC-001: stale document headers | OPEN, LOW |
| Proposed partial indexes for Report 5 | Not applied; awaits developer decision |

### Current Blocking Issues

None.

---

## Phase 14 - Issue Updates (2026-12-04)

### Proposed Partial Indexes for Report 5

- Status: RESOLVED. Applied by migration 001.
- Report 5 improved from 18.5 ms to 5.6 ms.
- No measurable benchmark cost. See PERFORMANCE_ANALYSIS.md,
  section 10.

### NEW - Benchmark Run-to-Run Variation

- Severity: LOW
- Status: ACCEPTED - documented.
- At 20 workers, three sessions gave 3,405.9, 3,765.9 and 3,771.9 TPS
  on the same machine.
- Single runs cannot show differences smaller than about 10%.
- Repeated sessions, or a dedicated machine, would be needed for
  finer comparisons.

---

## Phase 15 - Issue Updates (2026-12-04)

### RISK-005 - processed_at Records Transaction Start Time

- Status: RESOLVED.
- processed_at and accounts.updated_at now use clock_timestamp().
- Before the fix, CompletionTimestampTest showed processed_at only
  4.5 ms after created_at, although the deposit had waited more than
  600 ms for a row lock. After the fix the test passes.
- See DEVELOPMENT_PROGRESS.md, Phase 15.

### Open Items

| Item | Status |
|---|---|
| RISK-007: orphan PROCESSING rows | ACCEPTED, documented limitation |
| DOC-001: stale document headers | OPEN, LOW |
| Benchmark run-to-run variation | ACCEPTED, documented |

---

## Phase 17 - Presentation UI Issues (2026-12-05)

### UI-001 - The UI Has No Authentication

- Status: ACCEPTED, documented limitation.
- Anyone who can open the page can submit transactions and reset
  banking_benchmark_db.
- Mitigation: the server listens on 127.0.0.1 only, so it cannot be
  reached from other machines, and it only uses the benchmark
  database.
- A deployment would need authentication, HTTPS and CSRF protection.

### UI-002 - A Simulation Resets the Benchmark Database

- Status: ACCEPTED, by design.
- The same reset is used by the benchmark command, so every run
  starts from the same state.
- The browser asks for confirmation first.
- Data entered manually in the UI is removed by the next simulation.

### UI-003 - Frontend Has No Automated Tests

- Status: OPEN, LOW.
- The API is covered by ApiControllerTest and UiIntegrationTest.
- The JavaScript was verified manually with screenshots; see
  DEVELOPMENT_PROGRESS.md, Phase 17.

### Open Items

| Item | Status |
|---|---|
| RISK-007: orphan PROCESSING rows | ACCEPTED, documented limitation |
| DOC-001: stale document headers | OPEN, LOW |
| Benchmark run-to-run variation | ACCEPTED, documented |
| UI-001: no authentication (local only) | ACCEPTED, documented limitation |
| UI-002: simulation resets benchmark data | ACCEPTED, by design |
| UI-003: no automated frontend tests | OPEN, LOW |

---

## Phase 18 - Reviewer Feedback Changes (2026-12-05)

### UI-004: Input Rules Exist in Two Places

**Severity:** LOW
**Status:** ACCEPTED

The browser repeats the format rules of TransactionRequestValidator
(required fields, lengths, amount format and limit, different
transfer accounts). If the two copies diverge, the browser may accept
or refuse input that the server treats differently. Data stays safe:
the server validates every request. A change to the validator must be
copied to app.js (validateTransaction).

### UI-003 Update

The browser validation was checked once with a script in headless
Edge (DEVELOPMENT_PROGRESS.md, Phase 18). It is still not part of
`mvn test`; UI-003 stays OPEN.

### PERF-001: Performance Test Duration

**Severity:** LOW
**Status:** ACCEPTED

WorkerComparisonPerformanceTest takes about 2.5 minutes and resets
banking_benchmark_db. It is therefore excluded from `mvn test` and
runs only with `mvn test -Pperformance`. It asserts no fixed TPS
value, so it detects correctness problems, not small slowdowns.

### FIX: Concurrency Demo Account Number Collision

**Status:** FIXED

Two concurrency demos in the same millisecond received the same
account number and failed with a duplicate key. Found by `mvn test`;
fixed with a strictly increasing counter.

### Open Items

| Item | Status |
|---|---|
| RISK-007: orphan PROCESSING rows | ACCEPTED, documented limitation |
| DOC-001: stale document headers | OPEN, LOW |
| Benchmark run-to-run variation | ACCEPTED, documented |
| UI-001: no authentication (local only) | ACCEPTED, documented limitation |
| UI-002: simulation resets benchmark data | ACCEPTED, by design |
| UI-003: no automated frontend tests | OPEN, LOW |
| UI-004: input rules in two places | ACCEPTED, server is authoritative |
| PERF-001: performance test excluded from default run | ACCEPTED, by design |

## Phase 19 - Reviewer Walkthrough Changes (2026-12-05)

### DB-001: Migration 002 Must Be Run on Existing Databases

**Severity:** MEDIUM (setup)
**Status:** ACCEPTED, documented in README

The application now reads customers.kyc_status and may write status
FROZEN and channel UPI. A database created from an older schema.sql
fails at the first locked account read until
database/migrations/002_frozen_kyc_upi.sql is run as postgres. The
migration only adds a column with a default and widens three CHECK
constraints; it deletes nothing.

### UI-005: Admin Changes Have No Login

**Severity:** LOW (local presentation only)
**Status:** ACCEPTED, same as UI-001

Account controls can freeze accounts and change KYC without a login.
They write only to banking_benchmark_db, are logged
(ADMIN_ACCOUNT_STATUS_CHANGED, ADMIN_KYC_STATUS_CHANGED) and the
server listens on 127.0.0.1 only.

### UI-006: Browser Account Checks Are a Snapshot

**Severity:** LOW
**Status:** ACCEPTED, by design

The New Transaction page checks account status, KYC and balance
before sending. Another operation can change them between this check
and the request, so the browser can pass a request that the server
then fails. The server repeats every check on the locked row and is
the authority (UI-004). Account lookups are case-sensitive in the
browser; the page names the correct spelling.

### LOG-001: Trace Reads Only the Local UI Log

**Severity:** LOW
**Status:** ACCEPTED

Transaction trace searches the last 8 MB of logs/banking-ui.log. The
file is not rotated, and older lines, or lines written by the
benchmark command or tests, are not searched. Simulation runs log
only errors (ADR-028), so their transactions show database rows but
few log lines.

### Open Items

| Item | Status |
|---|---|
| DB-001: migration 002 on existing databases | ACCEPTED, documented |
| UI-005: admin changes without login | ACCEPTED, local only |
| UI-006: browser account checks are a snapshot | ACCEPTED, server authoritative |
| LOG-001: trace reads only the local UI log | ACCEPTED |
| UI-003: no automated frontend tests | OPEN, LOW (browser checks run by script, Phase 19) |
