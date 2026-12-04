package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.util.MonetaryConstants;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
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
 * Integration tests for deposit processing (CORE-04.2).
 *
 * <p>Not @Transactional: processing commits in its own transactions.
 * Fixtures use unique identifiers. Cleanup verifies the database
 * identity first and deletes only this test's rows, in foreign key
 * order.
 */
@SpringBootTest
@ActiveProfiles("test")
class DepositProcessingTest {

    private static final int CONCURRENT_THREADS = 10;

    @Autowired
    private TransactionProcessingService processingService;

    @Autowired
    private TransactionRequestValidator validator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String runId;
    private long customerId;
    private String activeAccount;
    private String inactiveAccount;

    @BeforeEach
    void setUp() {

        assertTestDatabase();

        runId = UUID.randomUUID().toString().substring(0, 8)
                .toUpperCase();

        customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Deposit Test Customer",
                "deposit-" + runId + "@test.com"
        );

        activeAccount = createAccount("A", "1000.00", "ACTIVE");
        inactiveAccount = createAccount("I", "1000.00", "INACTIVE");
    }

    @AfterEach
    void cleanUp() {

        assertTestDatabase();

        String ownedTransactions = """
                SELECT id FROM transactions
                WHERE transaction_id LIKE ?
                """;

        jdbcTemplate.update("DELETE FROM failed_transactions "
                + "WHERE transaction_id IN (" + ownedTransactions + ")",
                txPrefix() + "%");
        jdbcTemplate.update("DELETE FROM transaction_audit "
                + "WHERE transaction_id IN (" + ownedTransactions + ")",
                txPrefix() + "%");
        jdbcTemplate.update(
                "DELETE FROM transactions WHERE transaction_id LIKE ?",
                txPrefix() + "%");
        jdbcTemplate.update(
                "DELETE FROM accounts WHERE customer_id = ?", customerId);
        jdbcTemplate.update(
                "DELETE FROM customers WHERE customer_id = ?", customerId);
    }

    @Test
    void shouldDepositAndCommitAllRecords() {

        TransactionResult result = processingService.process(
                deposit("1", activeAccount, "500.50"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertNull(result.getErrorCategory());
        assertFalse(result.isDuplicate());

        assertBalance(activeAccount, "1500.50");

        assertEquals("SUCCESS", jdbcTemplate.queryForObject(
                "SELECT status FROM transactions WHERE transaction_id = ?",
                String.class, txId("1")));

        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                """
                SELECT destination_account_id IS NOT NULL
                   AND source_account_id IS NULL
                   AND processed_at IS NOT NULL
                FROM transactions WHERE transaction_id = ?
                """,
                Boolean.class, txId("1")));

        assertEquals(List.of("SUCCESS"), auditResults("1"));
        assertEquals(0L, failureCount("1"));
    }

    @Test
    void shouldFailWhenAccountDoesNotExist() {

        TransactionResult result = processingService.process(
                deposit("1", "NO-SUCH-" + runId, "500.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_NOT_FOUND);
    }

    @Test
    void shouldFailWhenAccountIsInactive() {

        TransactionResult result = processingService.process(
                deposit("1", inactiveAccount, "500.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_INACTIVE);
        assertBalance(inactiveAccount, "1000.00");
    }

    @Test
    void shouldFailWhenMaximumBalanceWouldBeExceeded() {

        String nearlyFull = createAccount("F",
                MonetaryConstants.MAX_ACCOUNT_BALANCE
                        .subtract(new BigDecimal("10.00")).toPlainString(),
                "ACTIVE");

        TransactionResult result = processingService.process(
                deposit("1", nearlyFull, "20.00"));

        assertFailed(result, "1", ErrorCategory.BALANCE_LIMIT_EXCEEDED);
        assertBalance(nearlyFull, MonetaryConstants.MAX_ACCOUNT_BALANCE
                .subtract(new BigDecimal("10.00")).toPlainString());
    }

    @Test
    void shouldReplaySuccessfulDuplicateWithoutSecondCredit() {

        processingService.process(deposit("1", activeAccount, "500.00"));

        TransactionResult replay = processingService.process(
                deposit("1", activeAccount, "500.00"));

        assertEquals(TransactionStatus.SUCCESS, replay.getStatus());
        assertTrue(replay.isDuplicate());
        assertBalance(activeAccount, "1500.00");
        assertEquals(List.of("SUCCESS"), auditResults("1"));
    }

    @Test
    void shouldReplayFailedDuplicateWithOriginalCategory() {

        processingService.process(deposit("1", inactiveAccount, "500.00"));

        TransactionResult replay = processingService.process(
                deposit("1", inactiveAccount, "500.00"));

        assertEquals(TransactionStatus.FAILED, replay.getStatus());
        assertEquals(ErrorCategory.ACCOUNT_INACTIVE,
                replay.getErrorCategory());
        assertTrue(replay.isDuplicate());
        assertEquals(1L, failureCount("1"));
    }

    @Test
    void shouldRejectConflictingDuplicateWithoutFinancialImpact() {

        processingService.process(deposit("1", activeAccount, "500.00"));

        TransactionResult conflict = processingService.process(
                deposit("1", activeAccount, "9000.00"));

        assertEquals(TransactionStatus.REJECTED, conflict.getStatus());
        assertEquals(ErrorCategory.DUPLICATE_TRANSACTION,
                conflict.getErrorCategory());
        assertTrue(conflict.isDuplicate());
        assertBalance(activeAccount, "1500.00");
    }

    @Test
    void shouldNotClaimUnsupportedTransactionTypes() {

        ValidatedTransaction withdrawal = validator.validate(
                new TransactionRequest(txId("W"), "WITHDRAWAL",
                        activeAccount, null, "100.00", "ATM"));

        assertThrows(UnsupportedOperationException.class,
                () -> processingService.process(withdrawal));

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE transaction_id = ?",
                Long.class, txId("W")));
        assertBalance(activeAccount, "1000.00");
    }

    /** Lost-update check: concurrent deposits must all be applied. */
    @RepeatedTest(3)
    void shouldApplyEveryConcurrentDepositExactlyOnce() throws Exception {

        List<TransactionResult> results = runConcurrently(i ->
                deposit("C" + i, activeAccount, "100.00"));

        assertTrue(results.stream().allMatch(r ->
                r.getStatus() == TransactionStatus.SUCCESS));

        assertBalance(activeAccount, new BigDecimal("1000.00")
                .add(new BigDecimal("100.00")
                        .multiply(BigDecimal.valueOf(CONCURRENT_THREADS)))
                .toPlainString());
    }

    @RepeatedTest(3)
    void shouldCreditOnceWhenSameIdIsSubmittedConcurrently()
            throws Exception {

        List<TransactionResult> results = runConcurrently(i ->
                deposit("S", activeAccount, "250.00"));

        long nonDuplicateSuccesses = results.stream()
                .filter(r -> !r.isDuplicate())
                .filter(r -> r.getStatus() == TransactionStatus.SUCCESS)
                .count();

        assertEquals(1L, nonDuplicateSuccesses);
        assertEquals(CONCURRENT_THREADS - 1,
                results.stream().filter(TransactionResult::isDuplicate)
                        .count());
        assertBalance(activeAccount, "1250.00");
    }

    private interface RequestFactory {
        ValidatedTransaction create(int index);
    }

    private List<TransactionResult> runConcurrently(RequestFactory factory)
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(CONCURRENT_THREADS);
        CountDownLatch ready = new CountDownLatch(CONCURRENT_THREADS);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<TransactionResult>> futures = new ArrayList<>();

            for (int i = 0; i < CONCURRENT_THREADS; i++) {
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

    private void assertFailed(TransactionResult result,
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

    private ValidatedTransaction deposit(String idSuffix,
                                         String accountNumber,
                                         String amount) {

        return validator.validate(new TransactionRequest(
                txId(idSuffix), "DEPOSIT", null,
                accountNumber, amount, "BRANCH"));
    }

    private String createAccount(String suffix,
                                 String balance,
                                 String status) {

        String accountNumber = "DEP-" + runId + "-" + suffix;

        jdbcTemplate.update(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                """,
                accountNumber, customerId, new BigDecimal(balance), status);

        return accountNumber;
    }

    private void assertBalance(String accountNumber, String expected) {

        BigDecimal actual = jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE account_number = ?",
                BigDecimal.class, accountNumber);

        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "Expected balance " + expected + " but was " + actual);
    }

    private List<String> auditResults(String idSuffix) {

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

    private long failureCount(String idSuffix) {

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

    private String txPrefix() {
        return "DEP-TEST-" + runId + "-";
    }

    private String txId(String suffix) {
        return txPrefix() + suffix;
    }

    private void assertTestDatabase() {

        assertEquals("banking_test_db", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));

        assertEquals("banking_test_user", jdbcTemplate.queryForObject(
                "SELECT current_user", String.class));
    }
}
