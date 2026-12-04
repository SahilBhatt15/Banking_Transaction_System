package com.banking.transaction.repository;

import com.banking.transaction.model.TransactionAudit;
import com.banking.transaction.model.TransactionRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransactionAuditRepositoryWriteTest {

    @Autowired
    private TransactionAuditRepository auditRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long transactionId;

    @BeforeEach
    void setUp() {

        assertEquals(
                "banking_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                )
        );

        assertEquals(
                "banking_test_user",
                jdbcTemplate.queryForObject(
                        "SELECT current_user",
                        String.class
                )
        );

        TransactionRequest request = new TransactionRequest(
                "AUDIT-" + UUID.randomUUID(),
                "DEPOSIT",
                null,
                "ACC1001",
                "1500.00",
                "BRANCH"
        );

        transactionId = transactionRepository
                .insertProcessingTransaction(request);
    }

    @Test
    void shouldInsertAuditRecord() {

        long auditId = auditRepository.insertAudit(
                transactionId,
                "TRANSACTION_STARTED",
                "test-worker-1",
                "PROCESSING",
                0L,
                "Transaction processing started"
        );

        assertTrue(auditId > 0);

        TransactionAudit audit = auditRepository
                .findById(auditId)
                .orElseThrow();

        assertEquals(transactionId, audit.getTransactionId());
        assertEquals("TRANSACTION_STARTED", audit.getEventType());
        assertEquals("test-worker-1", audit.getThreadName());
        assertEquals("PROCESSING", audit.getResult());
        assertEquals(0L, audit.getDurationMs());

        assertEquals(
                "Transaction processing started",
                audit.getMessage()
        );

        assertNotNull(audit.getCreatedAt());
    }

    @Test
    void shouldStoreMultipleAuditRecords() {

        long firstAuditId = auditRepository.insertAudit(
                transactionId,
                "TRANSACTION_STARTED",
                "test-worker-1",
                "PROCESSING",
                0L,
                "Transaction started"
        );

        long secondAuditId = auditRepository.insertAudit(
                transactionId,
                "VALIDATION_COMPLETED",
                "test-worker-1",
                "SUCCESS",
                25L,
                "Validation completed"
        );

        List<TransactionAudit> audits =
                auditRepository.findByTransactionId(transactionId);

        assertEquals(2, audits.size());

        assertEquals(firstAuditId, audits.get(0).getAuditId());
        assertEquals(secondAuditId, audits.get(1).getAuditId());
    }

    @Test
    void shouldIncreaseAuditCountAfterInsert() {

        long initialCount = auditRepository.count();

        auditRepository.insertAudit(
                transactionId,
                "VALIDATION_COMPLETED",
                "test-worker-1",
                "SUCCESS",
                42L,
                "Validation completed"
        );

        assertEquals(
                initialCount + 1,
                auditRepository.count()
        );
    }
}