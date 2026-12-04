package com.banking.transaction.repository;

import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.service.TransactionRequestValidator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransactionRepositoryWriteTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransactionRequestValidator validator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long accountId;

    private TransactionRequest request;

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

        Long customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Transaction Write Test Customer",
                UUID.randomUUID() + "@test.com"
        );

        accountId = jdbcTemplate.queryForObject(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                RETURNING account_id
                """,
                Long.class,
                "TXN-WRITE-001",
                customerId,
                new BigDecimal("10000.00"),
                "ACTIVE"
        );

        request = new TransactionRequest(
                "TXN-" + UUID.randomUUID(),
                "DEPOSIT",
                null,
                "TXN-WRITE-001",
                "1500.50",
                "BRANCH"
        );
    }

    @Test
    void shouldInsertProcessingTransaction() {

        long id = transactionRepository
                .insertProcessingTransaction(request);

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertTrue(id > 0);

        assertEquals(
                request.getTransactionId(),
                transaction.getTransactionId()
        );

        assertEquals(
                TransactionStatus.PROCESSING,
                transaction.getStatus()
        );

        assertNull(transaction.getProcessedAt());
    }

    @Test
    void shouldClaimNewTransactionIdWithValidatedValues() {

        ValidatedTransaction validated = validator.validate(request);

        long id = transactionRepository
                .claimTransactionId(validated)
                .orElseThrow();

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertEquals(request.getTransactionId(),
                transaction.getTransactionId());
        assertEquals(TransactionStatus.PROCESSING,
                transaction.getStatus());
        assertEquals("DEPOSIT", transaction.getTransactionType());
        assertNull(transaction.getRequestedSourceAccount());
        assertEquals("TXN-WRITE-001",
                transaction.getRequestedDestinationAccount());
        assertEquals(new BigDecimal("1500.50"),
                transaction.getAmount());
        assertEquals("BRANCH", transaction.getChannel());
        assertNull(transaction.getProcessedAt());
    }

    @Test
    void shouldReturnEmptyWhenTransactionIdIsAlreadyClaimed() {

        ValidatedTransaction validated = validator.validate(request);

        assertTrue(transactionRepository
                .claimTransactionId(validated).isPresent());

        assertTrue(transactionRepository
                .claimTransactionId(validated).isEmpty());

        Long rows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE transaction_id = ?",
                Long.class,
                request.getTransactionId()
        );

        assertEquals(1L, rows);
    }

    @Test
    void shouldUpdateValidatedDetails() {

        long id = transactionRepository
                .insertProcessingTransaction(request);

        ValidatedTransaction validated =
                validator.validate(request);

        int updatedRows = transactionRepository
                .updateValidatedDetails(
                        id,
                        validated,
                        null,
                        accountId
                );

        assertEquals(1, updatedRows);

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertEquals(
                new BigDecimal("1500.50"),
                transaction.getAmount()
        );

        assertEquals(
                Long.valueOf(accountId),
                transaction.getDestinationAccountId()
        );

        assertNull(transaction.getSourceAccountId());

        assertEquals("DEPOSIT", transaction.getTransactionType());

        assertEquals("BRANCH", transaction.getChannel());
    }

    @Test
    void shouldMarkTransactionSuccessful() {

        long id = transactionRepository
                .insertProcessingTransaction(request);

        transactionRepository.updateValidatedDetails(
                id,
                validator.validate(request),
                null,
                accountId
        );

        int updatedRows = transactionRepository.updateFinalStatus(
                id,
                TransactionStatus.SUCCESS
        );

        assertEquals(1, updatedRows);

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertEquals(
                TransactionStatus.SUCCESS,
                transaction.getStatus()
        );

        assertNotNull(transaction.getProcessedAt());
    }

    @Test
    void shouldMarkTransactionFailed() {

        long id = transactionRepository
                .insertProcessingTransaction(request);

        int updatedRows = transactionRepository.updateFinalStatus(
                id,
                TransactionStatus.FAILED
        );

        assertEquals(1, updatedRows);

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus()
        );

        assertNotNull(transaction.getProcessedAt());
    }

    @Test
    void shouldMarkTransactionRejected() {

        long id = transactionRepository
                .insertProcessingTransaction(request);

        int updatedRows = transactionRepository.updateFinalStatus(
                id,
                TransactionStatus.REJECTED
        );

        assertEquals(1, updatedRows);

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertEquals(
                TransactionStatus.REJECTED,
                transaction.getStatus()
        );

        assertNotNull(transaction.getProcessedAt());
    }

    @Test
    void shouldNotOverwriteFinalStatus() {

        long id = transactionRepository
                .insertProcessingTransaction(request);

        transactionRepository.updateFinalStatus(
                id,
                TransactionStatus.FAILED
        );

        int updatedRows = transactionRepository.updateFinalStatus(
                id,
                TransactionStatus.REJECTED
        );

        assertEquals(0, updatedRows);

        Transaction transaction = transactionRepository
                .findById(id)
                .orElseThrow();

        assertEquals(
                TransactionStatus.FAILED,
                transaction.getStatus()
        );
    }
}