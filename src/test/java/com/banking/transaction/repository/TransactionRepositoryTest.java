package com.banking.transaction.repository;

import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long sourceAccountId;
    private long destinationAccountId;
    private long depositId;
    private long transferId;
    private long failedId;
    private long initialTransactionCount;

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

        initialTransactionCount = transactionRepository.count();

        long customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Transaction Test Customer",
                "transaction.test@example.com"
        );

        sourceAccountId = jdbcTemplate.queryForObject(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                RETURNING account_id
                """,
                Long.class,
                "TEST-TXN-001",
                customerId,
                new BigDecimal("10000.00"),
                "ACTIVE"
        );

        destinationAccountId = jdbcTemplate.queryForObject(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                RETURNING account_id
                """,
                Long.class,
                "TEST-TXN-002",
                customerId,
                new BigDecimal("5000.00"),
                "ACTIVE"
        );

        depositId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transactions
                    (transaction_id, transaction_type,
                     destination_account_id,
                     requested_destination_account,
                     requested_amount, amount, channel,
                     status, processed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                RETURNING id
                """,
                Long.class,
                "TEST-DEPOSIT-001",
                "DEPOSIT",
                sourceAccountId,
                "TEST-TXN-001",
                "2000.50",
                new BigDecimal("2000.50"),
                "ATM",
                "SUCCESS"
        );

        transferId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transactions
                    (transaction_id, transaction_type,
                     source_account_id, destination_account_id,
                     requested_source_account,
                     requested_destination_account,
                     requested_amount, amount, channel,
                     status, processed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                        CURRENT_TIMESTAMP)
                RETURNING id
                """,
                Long.class,
                "TEST-TRANSFER-001",
                "TRANSFER",
                sourceAccountId,
                destinationAccountId,
                "TEST-TXN-001",
                "TEST-TXN-002",
                "1000.00",
                new BigDecimal("1000.00"),
                "MOBILE_BANKING",
                "SUCCESS"
        );

        failedId = jdbcTemplate.queryForObject(
                """
                INSERT INTO transactions
                    (transaction_id, transaction_type,
                     source_account_id,
                     requested_source_account,
                     requested_amount, amount, channel,
                     status, processed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                RETURNING id
                """,
                Long.class,
                "TEST-WITHDRAWAL-001",
                "WITHDRAWAL",
                sourceAccountId,
                "TEST-TXN-001",
                "50000.00",
                new BigDecimal("50000.00"),
                "ATM",
                "FAILED"
        );
    }

    @Test
    void shouldFindTransactionById() {

        Transaction transaction = transactionRepository
                .findById(depositId)
                .orElseThrow();

        assertEquals(depositId, transaction.getId());
        assertEquals("TEST-DEPOSIT-001",
                transaction.getTransactionId());
        assertEquals("DEPOSIT", transaction.getTransactionType());
        assertEquals(TransactionStatus.SUCCESS,
                transaction.getStatus());

        assertNotNull(transaction.getCreatedAt());
        assertNotNull(transaction.getProcessedAt());
    }

    @Test
    void shouldFindByExternalTransactionId() {

        Transaction transaction = transactionRepository
                .findByTransactionId("TEST-TRANSFER-001")
                .orElseThrow();

        assertEquals(transferId, transaction.getId());
    }

    @Test
    void shouldPreserveAmountPrecision() {

        Transaction transaction = transactionRepository
                .findById(depositId)
                .orElseThrow();

        assertEquals(
                new BigDecimal("2000.50"),
                transaction.getAmount()
        );

        assertEquals("2000.50",
                transaction.getRequestedAmount());
    }

    @Test
    void shouldPreserveNullableAccountIds() {

        Transaction deposit = transactionRepository
                .findById(depositId)
                .orElseThrow();

        Transaction withdrawal = transactionRepository
                .findById(failedId)
                .orElseThrow();

        assertNull(deposit.getSourceAccountId());
        assertEquals(sourceAccountId,
                deposit.getDestinationAccountId());

        assertNull(withdrawal.getDestinationAccountId());
        assertEquals(sourceAccountId,
                withdrawal.getSourceAccountId());
    }

    @Test
    void shouldFindTransactionsByAccountId() {

        List<Transaction> sourceHistory =
                transactionRepository.findByAccountId(
                        sourceAccountId
                );

        List<Transaction> destinationHistory =
                transactionRepository.findByAccountId(
                        destinationAccountId
                );

        assertEquals(3, sourceHistory.size());
        assertEquals(1, destinationHistory.size());

        assertEquals(
                transferId,
                destinationHistory.get(0).getId()
        );
    }

    @Test
    void shouldFindTransactionsByStatus() {

        List<Transaction> successfulTransactions =
                transactionRepository.findByStatus(
                        TransactionStatus.SUCCESS
                );

        List<Transaction> failedTransactions =
                transactionRepository.findByStatus(
                        TransactionStatus.FAILED
                );

        assertTrue(successfulTransactions.stream().anyMatch(
                transaction -> transaction.getId() == depositId
        ));

        assertTrue(successfulTransactions.stream().anyMatch(
                transaction -> transaction.getId() == transferId
        ));

        assertTrue(failedTransactions.stream().anyMatch(
                transaction -> transaction.getId() == failedId
        ));
    }

    @Test
    void shouldReturnEmptyForNonExistingTransaction() {

        assertTrue(
                transactionRepository.findById(-1L).isEmpty()
        );

        assertTrue(
                transactionRepository
                        .findByTransactionId("NON-EXISTING-TXN")
                        .isEmpty()
        );
    }

    @Test
    void shouldCountTransactions() {

        assertEquals(
                initialTransactionCount + 3,
                transactionRepository.count()
        );
    }
}