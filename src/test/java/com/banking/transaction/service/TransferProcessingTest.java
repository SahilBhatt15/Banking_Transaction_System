package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.util.MonetaryConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for transfer processing (CORE-04.4).
 * Fixtures and cleanup: {@link ProcessingIntegrationTestSupport}.
 */
class TransferProcessingTest extends ProcessingIntegrationTestSupport {

    private String accountA;
    private String accountB;
    private String inactiveAccount;

    @BeforeEach
    void createAccounts() {
        accountA = createAccount("A", "1000.00", "ACTIVE");
        accountB = createAccount("B", "500.00", "ACTIVE");
        inactiveAccount = createAccount("I", "1000.00", "INACTIVE");
    }

    @Test
    void shouldTransferAndCommitAllRecords() {

        TransactionResult result = processingService.process(
                transfer("1", accountA, accountB, "300.25"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertBalance(accountA, "699.75");
        assertBalance(accountB, "800.25");

        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                """
                SELECT t.status = 'SUCCESS'
                   AND t.source_account_id = s.account_id
                   AND t.destination_account_id = d.account_id
                   AND t.processed_at IS NOT NULL
                FROM transactions t
                JOIN accounts s ON s.account_number = ?
                JOIN accounts d ON d.account_number = ?
                WHERE t.transaction_id = ?
                """,
                Boolean.class, accountA, accountB, txId("1")));

        assertEquals(List.of("SUCCESS"), auditResults("1"));
        assertEquals(0L, failureCount("1"));
    }

    @Test
    void shouldTransferFromHigherToLowerAccountId() {

        TransactionResult result = processingService.process(
                transfer("1", accountB, accountA, "500.00"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertBalance(accountA, "1500.00");
        assertBalance(accountB, "0.00");
    }

    @Test
    void shouldFailWithInsufficientBalanceAndChangeNeitherAccount() {

        TransactionResult result = processingService.process(
                transfer("1", accountB, accountA, "500.01"));

        assertFailed(result, "1", ErrorCategory.INSUFFICIENT_BALANCE);
        assertBalance(accountA, "1000.00");
        assertBalance(accountB, "500.00");
    }

    @Test
    void shouldFailWhenSourceIsInactive() {

        TransactionResult result = processingService.process(
                transfer("1", inactiveAccount, accountA, "100.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_INACTIVE);
        assertBalance(inactiveAccount, "1000.00");
        assertBalance(accountA, "1000.00");
    }

    @Test
    void shouldFailWhenDestinationIsInactive() {

        TransactionResult result = processingService.process(
                transfer("1", accountA, inactiveAccount, "100.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_INACTIVE);
        assertBalance(accountA, "1000.00");
        assertBalance(inactiveAccount, "1000.00");
    }

    @Test
    void shouldFailWhenSourceDoesNotExist() {

        TransactionResult result = processingService.process(
                transfer("1", "NO-SUCH-" + runId, accountA, "100.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_NOT_FOUND);
        assertBalance(accountA, "1000.00");
    }

    @Test
    void shouldFailWhenDestinationDoesNotExist() {

        TransactionResult result = processingService.process(
                transfer("1", accountA, "NO-SUCH-" + runId, "100.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_NOT_FOUND);
        assertBalance(accountA, "1000.00");
    }

    @Test
    void shouldFailWhenDestinationBalanceLimitWouldBeExceeded() {

        String nearlyFull = createAccount("F",
                MonetaryConstants.MAX_ACCOUNT_BALANCE
                        .subtract(new BigDecimal("10.00")).toPlainString(),
                "ACTIVE");

        TransactionResult result = processingService.process(
                transfer("1", accountA, nearlyFull, "20.00"));

        assertFailed(result, "1", ErrorCategory.BALANCE_LIMIT_EXCEEDED);
        assertBalance(accountA, "1000.00");
    }

    @Test
    void shouldTransferOnceForRepeatedId() {

        processingService.process(transfer("1", accountA, accountB, "100.00"));

        TransactionResult replay = processingService.process(
                transfer("1", accountA, accountB, "100.00"));

        assertEquals(TransactionStatus.SUCCESS, replay.getStatus());
        assertTrue(replay.isDuplicate());
        assertBalance(accountA, "900.00");
        assertBalance(accountB, "600.00");
    }

    /**
     * Deadlock check: transfers A to B and B to A run at the same time.
     * With ascending ID lock ordering, all must succeed without any
     * DATABASE_ERROR (PostgreSQL reports a deadlock as SQLState 40P01).
     */
    @RepeatedTest(5)
    void shouldNotDeadlockOnOpposingConcurrentTransfers() throws Exception {

        String x = createAccount("X", "10000.00", "ACTIVE");
        String y = createAccount("Y", "10000.00", "ACTIVE");

        List<TransactionResult> results = runConcurrently(
                CONCURRENT_THREADS,
                i -> i % 2 == 0
                        ? transfer("D" + i, x, y, "100.00")
                        : transfer("D" + i, y, x, "100.00"));

        assertEquals(0L, results.stream()
                        .filter(r -> r.getErrorCategory()
                                == ErrorCategory.DATABASE_ERROR)
                        .count(),
                "No transfer may fail with a database error or deadlock");

        assertTrue(results.stream().allMatch(r ->
                r.getStatus() == TransactionStatus.SUCCESS));

        // Five transfers in each direction: balances return to start.
        assertBalance(x, "10000.00");
        assertBalance(y, "10000.00");
    }

    /**
     * Conservation check: a ring of concurrent transfers between three
     * accounts. Some fail for insufficient balance, but the total is
     * unchanged and no balance becomes negative.
     */
    @RepeatedTest(3)
    void shouldConserveTotalAcrossConcurrentTransferRing() throws Exception {

        String[] ring = {
                createAccount("R0", "300.00", "ACTIVE"),
                createAccount("R1", "300.00", "ACTIVE"),
                createAccount("R2", "300.00", "ACTIVE")
        };

        List<TransactionResult> results = runConcurrently(
                CONCURRENT_THREADS,
                i -> transfer("R" + i, ring[i % 3], ring[(i + 1) % 3],
                        "200.00"));

        for (TransactionResult result : results) {
            assertTrue(result.getStatus() == TransactionStatus.SUCCESS
                    || result.getErrorCategory()
                            == ErrorCategory.INSUFFICIENT_BALANCE,
                    "Unexpected outcome: " + result.getErrorCategory());
        }

        BigDecimal total = BigDecimal.ZERO;
        for (String account : ring) {
            BigDecimal balance = balanceOf(account);
            assertTrue(balance.signum() >= 0);
            total = total.add(balance);
        }

        assertEquals(0, new BigDecimal("900.00").compareTo(total));
    }
}
