package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.util.MonetaryConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for deposit processing (CORE-04.2).
 * Fixtures and cleanup: {@link ProcessingIntegrationTestSupport}.
 */
class DepositProcessingTest extends ProcessingIntegrationTestSupport {

    private String activeAccount;
    private String inactiveAccount;

    @BeforeEach
    void createAccounts() {
        activeAccount = createAccount("A", "1000.00", "ACTIVE");
        inactiveAccount = createAccount("I", "1000.00", "INACTIVE");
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

        ValidatedTransaction transfer = validator.validate(
                new TransactionRequest(txId("T"), "TRANSFER",
                        activeAccount, inactiveAccount, "100.00", "ATM"));

        assertThrows(UnsupportedOperationException.class,
                () -> processingService.process(transfer));

        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE transaction_id = ?",
                Long.class, txId("T")));
        assertBalance(activeAccount, "1000.00");
    }

    /** Lost-update check: concurrent deposits must all be applied. */
    @RepeatedTest(3)
    void shouldApplyEveryConcurrentDepositExactlyOnce() throws Exception {

        List<TransactionResult> results = runConcurrently(
                CONCURRENT_THREADS,
                i -> deposit("C" + i, activeAccount, "100.00"));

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

        List<TransactionResult> results = runConcurrently(
                CONCURRENT_THREADS,
                i -> deposit("S", activeAccount, "250.00"));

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
}
