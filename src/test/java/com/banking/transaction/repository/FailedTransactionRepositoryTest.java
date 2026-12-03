package com.banking.transaction.repository;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.FailedTransaction;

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
class FailedTransactionRepositoryTest {

    @Autowired
    private FailedTransactionRepository failedTransactionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long firstTransactionId;
    private long secondTransactionId;
    private long firstFailureId;
    private long secondFailureId;
    private long initialFailureCount;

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

        initialFailureCount = failedTransactionRepository.count();

        firstTransactionId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transactions
                    (transaction_id, transaction_type,
                     status, processed_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                RETURNING id
                """,
                Long.class,
                "TEST-FAILURE-TXN-001",
                "WITHDRAWAL",
                "FAILED"
        );

        secondTransactionId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transactions
                    (transaction_id, transaction_type,
                     status, processed_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                RETURNING id
                """,
                Long.class,
                "TEST-FAILURE-TXN-002",
                "DEPOSIT",
                "REJECTED"
        );

        firstFailureId = jdbcTemplate.queryForObject(
                """
                INSERT INTO failed_transactions
                    (transaction_id, error_category, failure_reason)
                VALUES (?, ?, ?)
                RETURNING failure_id
                """,
                Long.class,
                firstTransactionId,
                "INSUFFICIENT_BALANCE",
                "Withdrawal amount exceeds available balance."
        );

        secondFailureId = jdbcTemplate.queryForObject(
                """
                INSERT INTO failed_transactions
                    (transaction_id, error_category, failure_reason)
                VALUES (?, ?, ?)
                RETURNING failure_id
                """,
                Long.class,
                secondTransactionId,
                "INVALID_AMOUNT",
                "Transaction amount must be positive."
        );
    }

    @Test
    void shouldFindFailureById() {

        FailedTransaction failure = failedTransactionRepository
                .findById(firstFailureId)
                .orElseThrow();

        assertEquals(firstFailureId, failure.getFailureId());

        assertEquals(
                firstTransactionId,
                failure.getTransactionId()
        );

        assertEquals(
                ErrorCategory.INSUFFICIENT_BALANCE,
                failure.getErrorCategory()
        );

        assertNotNull(failure.getCreatedAt());
    }

    @Test
    void shouldFindFailuresByTransactionId() {

        List<FailedTransaction> failures =
                failedTransactionRepository
                        .findByTransactionId(firstTransactionId);

        assertEquals(1, failures.size());

        assertEquals(
                firstFailureId,
                failures.get(0).getFailureId()
        );
    }

    @Test
    void shouldFindFailuresByErrorCategory() {

        List<FailedTransaction> insufficientBalanceFailures =
                failedTransactionRepository.findByErrorCategory(
                        ErrorCategory.INSUFFICIENT_BALANCE
                );

        List<FailedTransaction> invalidAmountFailures =
                failedTransactionRepository.findByErrorCategory(
                        ErrorCategory.INVALID_AMOUNT
                );

        assertTrue(insufficientBalanceFailures.stream().anyMatch(
                failure -> failure.getFailureId() == firstFailureId
        ));

        assertTrue(invalidAmountFailures.stream().anyMatch(
                failure -> failure.getFailureId() == secondFailureId
        ));
    }

    @Test
    void shouldPreserveFailureReason() {

        FailedTransaction failure = failedTransactionRepository
                .findById(secondFailureId)
                .orElseThrow();

        assertEquals(
                "Transaction amount must be positive.",
                failure.getFailureReason()
        );
    }

    @Test
    void shouldReturnEmptyForNonExistingFailure() {

        assertTrue(
                failedTransactionRepository.findById(-1L).isEmpty()
        );

        assertTrue(
                failedTransactionRepository
                        .findByTransactionId(-1L)
                        .isEmpty()
        );
    }

    @Test
    void shouldCountFailureRecords() {

        assertEquals(
                initialFailureCount + 2,
                failedTransactionRepository.count()
        );
    }
}