package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for withdrawal processing (CORE-04.3), including
 * the mandatory concurrent withdrawal scenario from the assignment.
 * Fixtures and cleanup: {@link ProcessingIntegrationTestSupport}.
 */
class WithdrawalProcessingTest extends ProcessingIntegrationTestSupport {

    private String activeAccount;
    private String inactiveAccount;

    @BeforeEach
    void createAccounts() {
        activeAccount = createAccount("A", "1000.00", "ACTIVE");
        inactiveAccount = createAccount("I", "1000.00", "INACTIVE");
    }

    @Test
    void shouldWithdrawAndCommitAllRecords() {

        TransactionResult result = processingService.process(
                withdrawal("1", activeAccount, "250.25"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertNull(result.getErrorCategory());
        assertBalance(activeAccount, "749.75");

        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                """
                SELECT status = 'SUCCESS'
                   AND source_account_id IS NOT NULL
                   AND destination_account_id IS NULL
                   AND processed_at IS NOT NULL
                FROM transactions WHERE transaction_id = ?
                """,
                Boolean.class, txId("1")));

        assertEquals(List.of("SUCCESS"), auditResults("1"));
        assertEquals(0L, failureCount("1"));
    }

    @Test
    void shouldAllowWithdrawingTheEntireBalance() {

        TransactionResult result = processingService.process(
                withdrawal("1", activeAccount, "1000.00"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertBalance(activeAccount, "0.00");
    }

    @Test
    void shouldFailWithInsufficientBalanceByOnePaisa() {

        TransactionResult result = processingService.process(
                withdrawal("1", activeAccount, "1000.01"));

        assertFailed(result, "1", ErrorCategory.INSUFFICIENT_BALANCE);
        assertBalance(activeAccount, "1000.00");
    }

    @Test
    void shouldFailWhenAccountIsInactive() {

        TransactionResult result = processingService.process(
                withdrawal("1", inactiveAccount, "100.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_INACTIVE);
        assertBalance(inactiveAccount, "1000.00");
    }

    @Test
    void shouldFailWhenAccountDoesNotExist() {

        TransactionResult result = processingService.process(
                withdrawal("1", "NO-SUCH-" + runId, "100.00"));

        assertFailed(result, "1", ErrorCategory.ACCOUNT_NOT_FOUND);
    }

    @Test
    void shouldReplayInsufficientBalanceDuplicate() {

        processingService.process(withdrawal("1", activeAccount, "5000.00"));

        TransactionResult replay = processingService.process(
                withdrawal("1", activeAccount, "5000.00"));

        assertEquals(TransactionStatus.FAILED, replay.getStatus());
        assertEquals(ErrorCategory.INSUFFICIENT_BALANCE,
                replay.getErrorCategory());
        assertTrue(replay.isDuplicate());
        assertEquals(1L, failureCount("1"));
    }

    @Test
    void shouldDebitOnceForRepeatedWithdrawalId() {

        processingService.process(withdrawal("1", activeAccount, "300.00"));

        TransactionResult replay = processingService.process(
                withdrawal("1", activeAccount, "300.00"));

        assertEquals(TransactionStatus.SUCCESS, replay.getStatus());
        assertTrue(replay.isDuplicate());
        assertBalance(activeAccount, "700.00");
    }

    /**
     * Mandatory assignment scenario: balance 10000, concurrent
     * withdrawals of 7000 and 5000. Exactly one must succeed, and the
     * final balance must be 3000 or 5000, never negative.
     */
    @RepeatedTest(20)
    void mandatoryScenarioExactlyOneConcurrentWithdrawalSucceeds()
            throws Exception {

        String account = createAccount("M", "10000.00", "ACTIVE");
        String[] amounts = {"7000.00", "5000.00"};

        List<TransactionResult> results = runConcurrently(2,
                i -> withdrawal("M" + i, account, amounts[i]));

        List<TransactionResult> successes = results.stream()
                .filter(r -> r.getStatus() == TransactionStatus.SUCCESS)
                .toList();
        List<TransactionResult> failures = results.stream()
                .filter(r -> r.getStatus() == TransactionStatus.FAILED)
                .toList();

        assertEquals(1, successes.size(), "Exactly one must succeed");
        assertEquals(1, failures.size(), "Exactly one must fail");
        assertEquals(ErrorCategory.INSUFFICIENT_BALANCE,
                failures.get(0).getErrorCategory());

        String expectedBalance =
                successes.get(0).getTransactionId().equals(txId("M0"))
                        ? "3000.00"
                        : "5000.00";

        assertBalance(account, expectedBalance);
    }

    /** Ten withdrawals of 300 from 1000: exactly three can succeed. */
    @RepeatedTest(3)
    void shouldNeverOverdrawUnderHighContention() throws Exception {

        List<TransactionResult> results = runConcurrently(
                CONCURRENT_THREADS,
                i -> withdrawal("H" + i, activeAccount, "300.00"));

        long successes = results.stream()
                .filter(r -> r.getStatus() == TransactionStatus.SUCCESS)
                .count();
        long insufficient = results.stream()
                .filter(r -> r.getErrorCategory()
                        == ErrorCategory.INSUFFICIENT_BALANCE)
                .count();

        assertEquals(3L, successes);
        assertEquals(CONCURRENT_THREADS - 3L, insufficient);
        assertBalance(activeAccount, "100.00");
    }

    /**
     * Conservation check for mixed concurrent operations: the final
     * balance must equal the starting balance plus successful deposits
     * minus successful withdrawals.
     */
    @RepeatedTest(3)
    void shouldConserveBalanceForMixedConcurrentOperations()
            throws Exception {

        String account = createAccount("X", "200.00", "ACTIVE");

        List<TransactionResult> results = runConcurrently(
                CONCURRENT_THREADS,
                i -> i % 2 == 0
                        ? deposit("XD" + i, account, "100.00")
                        : withdrawal("XW" + i, account, "150.00"));

        BigDecimal expected = new BigDecimal("200.00");

        for (TransactionResult result : results) {
            if (result.getStatus() != TransactionStatus.SUCCESS) {
                assertEquals(ErrorCategory.INSUFFICIENT_BALANCE,
                        result.getErrorCategory());
                continue;
            }
            expected = result.getTransactionId().contains("-XD")
                    ? expected.add(new BigDecimal("100.00"))
                    : expected.subtract(new BigDecimal("150.00"));
        }

        assertTrue(expected.signum() >= 0);
        assertBalance(account, expected.toPlainString());
    }
}
