package com.banking.transaction.repository;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.FailedTransaction;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionStatus;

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
class FailedTransactionRepositoryWriteTest {

    @Autowired
    private FailedTransactionRepository failedTransactionRepository;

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
                "FAIL-" + UUID.randomUUID(),
                "WITHDRAWAL",
                "ACC1001",
                null,
                "15000.00",
                "ATM"
        );

        transactionId = transactionRepository
                .insertProcessingTransaction(request);

        transactionRepository.updateFinalStatus(
                transactionId,
                TransactionStatus.FAILED
        );
    }

    @Test
    void shouldInsertFailureRecord() {

        long failureId = failedTransactionRepository.insertFailure(
                transactionId,
                ErrorCategory.INSUFFICIENT_BALANCE,
                "Insufficient account balance"
        );

        assertTrue(failureId > 0);

        FailedTransaction failure = failedTransactionRepository
                .findById(failureId)
                .orElseThrow();

        assertEquals(transactionId, failure.getTransactionId());

        assertEquals(
                ErrorCategory.INSUFFICIENT_BALANCE,
                failure.getErrorCategory()
        );

        assertEquals(
                "Insufficient account balance",
                failure.getFailureReason()
        );

        assertNotNull(failure.getCreatedAt());
    }

    @Test
    void shouldRetrieveFailureByTransactionId() {

        long failureId = failedTransactionRepository.insertFailure(
                transactionId,
                ErrorCategory.ACCOUNT_INACTIVE,
                "Account is inactive"
        );

        List<FailedTransaction> failures =
                failedTransactionRepository
                        .findByTransactionId(transactionId);

        assertEquals(1, failures.size());

        assertEquals(
                failureId,
                failures.get(0).getFailureId()
        );

        assertEquals(
                ErrorCategory.ACCOUNT_INACTIVE,
                failures.get(0).getErrorCategory()
        );
    }

    @Test
    void shouldRetrieveFailureByErrorCategory() {

        long failureId = failedTransactionRepository.insertFailure(
                transactionId,
                ErrorCategory.ACCOUNT_NOT_FOUND,
                "Account does not exist"
        );

        List<FailedTransaction> failures =
                failedTransactionRepository.findByErrorCategory(
                        ErrorCategory.ACCOUNT_NOT_FOUND
                );

        assertTrue(
                failures.stream().anyMatch(
                        failure -> failure.getFailureId() == failureId
                )
        );
    }

    @Test
    void shouldIncreaseFailureCountAfterInsert() {

        long initialCount = failedTransactionRepository.count();

        failedTransactionRepository.insertFailure(
                transactionId,
                ErrorCategory.DATABASE_ERROR,
                "Database operation failed"
        );

        assertEquals(
                initialCount + 1,
                failedTransactionRepository.count()
        );
    }
}