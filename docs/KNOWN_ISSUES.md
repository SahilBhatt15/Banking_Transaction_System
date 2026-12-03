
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