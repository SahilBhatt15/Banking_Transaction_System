package com.banking.transaction.repository;

import com.banking.transaction.model.TransactionAudit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransactionAuditRepositoryTest {

    @Autowired
    private TransactionAuditRepository transactionAuditRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long transactionId;
    private long firstAuditId;
    private long secondAuditId;
    private long initialAuditCount;

    @BeforeEach
    void setUp() {

        assertEquals(
                "banking_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()", String.class
                )
        );

        assertEquals(
                "banking_test_user",
                jdbcTemplate.queryForObject(
                        "SELECT current_user", String.class
                )
        );

        initialAuditCount = transactionAuditRepository.count();

        transactionId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transactions
                    (transaction_id, status)
                VALUES (?, ?)
                RETURNING id
                """,
                Long.class,
                "TEST-AUDIT-TXN-001",
                "PROCESSING"
        );

        firstAuditId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transaction_audit
                    (transaction_id, event_type, thread_name,
                     result, duration_ms, message)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING audit_id
                """,
                Long.class,
                transactionId,
                "TRANSACTION_RECEIVED",
                "banking-worker-1",
                "PROCESSING",
                0L,
                "Transaction received for processing."
        );

        secondAuditId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transaction_audit
                    (transaction_id, event_type, thread_name,
                     result, duration_ms, message)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING audit_id
                """,
                Long.class,
                transactionId,
                "ACCOUNT_LOCKED",
                "banking-worker-1",
                "PROCESSING",
                12L,
                "Account row lock acquired."
        );
    }

    @Test
    void shouldFindAuditById() {

        TransactionAudit audit = transactionAuditRepository
                .findById(firstAuditId)
                .orElseThrow();

        assertEquals(firstAuditId, audit.getAuditId());
        assertEquals(transactionId, audit.getTransactionId());
        assertEquals("TRANSACTION_RECEIVED", audit.getEventType());
        assertEquals("banking-worker-1", audit.getThreadName());
        assertEquals("PROCESSING", audit.getResult());

        assertNotNull(audit.getCreatedAt());
    }

    @Test
    void shouldFindAuditRecordsByTransactionId() {

        List<TransactionAudit> audits =
                transactionAuditRepository
                        .findByTransactionId(transactionId);

        assertEquals(2, audits.size());

        assertEquals(firstAuditId, audits.get(0).getAuditId());
        assertEquals(secondAuditId, audits.get(1).getAuditId());
    }

    @Test
    void shouldPreserveDurationAndMessage() {

        TransactionAudit audit = transactionAuditRepository
                .findById(secondAuditId)
                .orElseThrow();

        assertEquals(12L, audit.getDurationMs());

        assertEquals(
                "Account row lock acquired.",
                audit.getMessage()
        );
    }

    @Test
    void shouldReturnEmptyForNonExistingAudit() {

        assertTrue(
                transactionAuditRepository
                        .findById(-1L)
                        .isEmpty()
        );

        assertTrue(
                transactionAuditRepository
                        .findByTransactionId(-1L)
                        .isEmpty()
        );
    }

    @Test
    void shouldCountAuditRecords() {

        assertEquals(
                initialAuditCount + 2,
                transactionAuditRepository.count()
        );
    }
}