package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Shared fixtures for transaction processing integration tests.
 *
 * <p>Not @Transactional: processing commits in its own transactions,
 * so test rollback cannot undo it. Every fixture uses a unique run ID.
 * Cleanup verifies the database identity first and deletes only this
 * run's rows, in foreign key order.
 */
@SpringBootTest
@ActiveProfiles("test")
abstract class ProcessingIntegrationTestSupport {

    protected static final int CONCURRENT_THREADS = 10;

    @Autowired
    protected TransactionProcessingService processingService;

    @Autowired
    protected TransactionRequestValidator validator;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected String runId;
    protected long customerId;

    /**
     * Highest transactions.id before the test. Rejected rows have a NULL
     * transaction_id (ADR-020), so cleanup identifies them by
     * id > this value. Test classes run sequentially, so no other test
     * creates rows in this window.
     */
    private long maxTransactionIdBefore;

    @BeforeEach
    void createCustomer() {

        assertTestDatabase();

        maxTransactionIdBefore = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(id), 0) FROM transactions",
                Long.class);

        runId = UUID.randomUUID().toString().substring(0, 8)
                .toUpperCase();

        customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Processing Test Customer",
                "processing-" + runId + "@test.com"
        );
    }

    @AfterEach
    void deleteOwnedRows() {

        assertTestDatabase();

        String ownedTransactions = """
                SELECT id FROM transactions
                WHERE transaction_id LIKE ?
                   OR (transaction_id IS NULL AND id > ?)
                """;

        Object[] owned = {txPrefix() + "%", maxTransactionIdBefore};

        jdbcTemplate.update("DELETE FROM failed_transactions "
                + "WHERE transaction_id IN (" + ownedTransactions + ")",
                owned);
        jdbcTemplate.update("DELETE FROM transaction_audit "
                + "WHERE transaction_id IN (" + ownedTransactions + ")",
                owned);
        jdbcTemplate.update("DELETE FROM transactions "
                + "WHERE id IN (" + ownedTransactions + ")",
                owned);
        jdbcTemplate.update(
                "DELETE FROM accounts WHERE customer_id = ?", customerId);
        jdbcTemplate.update(
                "DELETE FROM customers WHERE customer_id = ?", customerId);
    }

    protected ValidatedTransaction deposit(String idSuffix,
                                           String accountNumber,
                                           String amount) {

        return validator.validate(new TransactionRequest(
                txId(idSuffix), "DEPOSIT", null,
                accountNumber, amount, "BRANCH"));
    }

    protected ValidatedTransaction withdrawal(String idSuffix,
                                              String accountNumber,
                                              String amount) {

        return validator.validate(new TransactionRequest(
                txId(idSuffix), "WITHDRAWAL", accountNumber,
                null, amount, "ATM"));
    }

    protected ValidatedTransaction transfer(String idSuffix,
                                            String sourceAccount,
                                            String destinationAccount,
                                            String amount) {

        return validator.validate(new TransactionRequest(
                txId(idSuffix), "TRANSFER", sourceAccount,
                destinationAccount, amount, "INTERNET_BANKING"));
    }

    protected String createAccount(String suffix,
                                   String balance,
                                   String status) {

        String accountNumber = "PRC-" + runId + "-" + suffix;

        jdbcTemplate.update(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                """,
                accountNumber, customerId, new BigDecimal(balance), status);

        return accountNumber;
    }

    protected interface RequestFactory {
        ValidatedTransaction create(int index);
    }

    /**
     * Submits one request per thread, releases all threads together
     * with a CountDownLatch, and waits for every result with timeouts.
     */
    protected List<TransactionResult> runConcurrently(int threads,
                                                      RequestFactory factory)
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<TransactionResult>> futures = new ArrayList<>();

            for (int i = 0; i < threads; i++) {
                ValidatedTransaction request = factory.create(i);
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    assertTrue(start.await(10, TimeUnit.SECONDS));
                    return processingService.process(request);
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS),
                    "Worker threads did not start in time");
            start.countDown();

            List<TransactionResult> results = new ArrayList<>();
            for (Future<TransactionResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;

        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    protected void assertFailed(TransactionResult result,
                                String idSuffix,
                                ErrorCategory expectedCategory) {

        assertEquals(TransactionStatus.FAILED, result.getStatus());
        assertEquals(expectedCategory, result.getErrorCategory());
        assertFalse(result.isDuplicate());

        assertEquals("FAILED", jdbcTemplate.queryForObject(
                "SELECT status FROM transactions WHERE transaction_id = ?",
                String.class, txId(idSuffix)));

        assertEquals(expectedCategory.name(), jdbcTemplate.queryForObject(
                """
                SELECT f.error_category
                FROM failed_transactions f
                JOIN transactions t ON t.id = f.transaction_id
                WHERE t.transaction_id = ?
                """,
                String.class, txId(idSuffix)));

        assertEquals(List.of("FAILED"), auditResults(idSuffix));
    }

    protected void assertBalance(String accountNumber, String expected) {

        BigDecimal actual = balanceOf(accountNumber);

        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "Expected balance " + expected + " but was " + actual);
    }

    protected BigDecimal balanceOf(String accountNumber) {

        return jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE account_number = ?",
                BigDecimal.class, accountNumber);
    }

    protected List<String> auditResults(String idSuffix) {

        return jdbcTemplate.queryForList(
                """
                SELECT a.result
                FROM transaction_audit a
                JOIN transactions t ON t.id = a.transaction_id
                WHERE t.transaction_id = ?
                ORDER BY a.audit_id
                """,
                String.class, txId(idSuffix));
    }

    protected long failureCount(String idSuffix) {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM failed_transactions f
                JOIN transactions t ON t.id = f.transaction_id
                WHERE t.transaction_id = ?
                """,
                Long.class, txId(idSuffix));

        return count == null ? 0L : count;
    }

    /** Internal IDs of rejected (NULL transaction_id) rows from this test. */
    protected List<Long> rejectedRowIds() {

        return jdbcTemplate.queryForList(
                """
                SELECT id FROM transactions
                WHERE transaction_id IS NULL AND id > ?
                ORDER BY id
                """,
                Long.class, maxTransactionIdBefore);
    }

    protected String txPrefix() {
        return "PRC-TEST-" + runId + "-";
    }

    protected String txId(String suffix) {
        return txPrefix() + suffix;
    }

    private void assertTestDatabase() {

        assertEquals("banking_test_db", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));

        assertEquals("banking_test_user", jdbcTemplate.queryForObject(
                "SELECT current_user", String.class));
    }
}
