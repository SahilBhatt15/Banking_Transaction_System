package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the raw request entry point and rejection
 * persistence (CORE-04.5, ADR-018, ADR-020).
 * Fixtures and cleanup: {@link ProcessingIntegrationTestSupport}.
 */
class RejectionProcessingTest extends ProcessingIntegrationTestSupport {

    private String account;

    @BeforeEach
    void createAccounts() {
        account = createAccount("A", "1000.00", "ACTIVE");
    }

    @Test
    void shouldProcessValidRawRequest() {

        TransactionResult result = processingService.processRequest(
                new TransactionRequest(txId("1"), " deposit ", null,
                        " " + account + " ", "250.5", "atm"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertBalance(account, "1250.50");
        assertTrue(rejectedRowIds().isEmpty());
    }

    @Test
    void shouldRecordInvalidAmountAsRejected() {

        TransactionResult result = processingService.processRequest(
                new TransactionRequest(txId("1"), "WITHDRAWAL", account,
                        null, "-500", "ATM"));

        assertRejected(result, ErrorCategory.INVALID_AMOUNT, txId("1"));
        assertBalance(account, "1000.00");
    }

    @Test
    void shouldRecordSameAccountTransferAsRejected() {

        TransactionResult result = processingService.processRequest(
                new TransactionRequest(txId("1"), "TRANSFER", account,
                        account, "100.00", "ATM"));

        assertRejected(result, ErrorCategory.SAME_ACCOUNT_TRANSFER,
                txId("1"));
        assertBalance(account, "1000.00");
    }

    @Test
    void shouldRecordInvalidTypeAndChannelAsRejected() {

        assertRejected(processingService.processRequest(
                        new TransactionRequest(txId("1"), "LOAN", null,
                                account, "100.00", "ATM")),
                ErrorCategory.INVALID_TRANSACTION_TYPE, txId("1"));

        assertRejected(processingService.processRequest(
                        new TransactionRequest(txId("2"), "DEPOSIT", null,
                                account, "100.00", "PIGEON")),
                ErrorCategory.INVALID_CHANNEL, txId("2"));
    }

    @Test
    void shouldRecordNullRequestAsRejected() {

        TransactionResult result = processingService.processRequest(null);

        assertEquals(TransactionStatus.REJECTED, result.getStatus());
        assertEquals(ErrorCategory.INVALID_TRANSACTION_ID,
                result.getErrorCategory());
        assertEquals(1, rejectedRowIds().size());
    }

    /** ADR-020: a rejected request does not consume its ID. */
    @Test
    void shouldAllowCorrectedRequestToReuseRejectedId() {

        processingService.processRequest(new TransactionRequest(
                txId("1"), "DEPOSIT", null, account, "abc", "ATM"));

        TransactionResult corrected = processingService.processRequest(
                new TransactionRequest(txId("1"), "DEPOSIT", null,
                        account, "100.00", "ATM"));

        assertEquals(TransactionStatus.SUCCESS, corrected.getStatus());
        assertFalse(corrected.isDuplicate());
        assertBalance(account, "1100.00");
    }

    /**
     * An invalid request that reuses a committed ID is rejected for its
     * validation error. It does not hit the UNIQUE constraint, and the
     * original transaction is untouched.
     */
    @Test
    void shouldRejectInvalidRequestReusingCommittedIdSafely() {

        processingService.processRequest(new TransactionRequest(
                txId("1"), "DEPOSIT", null, account, "100.00", "ATM"));

        TransactionResult invalid = processingService.processRequest(
                new TransactionRequest(txId("1"), "DEPOSIT", null,
                        account, "0", "ATM"));

        assertRejected(invalid, ErrorCategory.INVALID_AMOUNT, txId("1"));
        assertBalance(account, "1100.00");
        assertEquals("SUCCESS", jdbcTemplate.queryForObject(
                "SELECT status FROM transactions WHERE transaction_id = ?",
                String.class, txId("1")));
    }

    /** Hostile raw input must be stored safely, not crash recording. */
    @Test
    void shouldPersistHostileRawFieldsSafely() {

        String nul = String.valueOf((char) 0);

        TransactionResult result = processingService.processRequest(
                new TransactionRequest(
                        txId("1") + "\r\nFAKE LOG LINE" + nul,
                        "DEP" + nul + "OSIT",
                        null,
                        account,
                        "9".repeat(5000),
                        "A" + nul + "TM"));

        assertEquals(TransactionStatus.REJECTED, result.getStatus());
        assertFalse(result.getTransactionId().contains("\n"));
        assertFalse(result.getTransactionId().contains("\r"));
        assertFalse(result.getTransactionId().contains(nul));

        Map<String, Object> row = rejectedRow();

        assertTrue(((String) row.get("requested_amount")).length() <= 100);
        assertFalse(((String) row.get("transaction_type")).contains(nul));
        assertFalse(((String) row.get("channel")).contains(nul));

        String reason = jdbcTemplate.queryForObject(
                "SELECT failure_reason FROM failed_transactions "
                        + "WHERE transaction_id = ?",
                String.class, row.get("id"));

        assertFalse(reason.contains("\n"));
        assertFalse(reason.contains(nul));
    }

    private void assertRejected(TransactionResult result,
                                ErrorCategory expectedCategory,
                                String expectedRawId) {

        assertEquals(TransactionStatus.REJECTED, result.getStatus());
        assertEquals(expectedCategory, result.getErrorCategory());
        assertEquals(expectedRawId, result.getTransactionId());
        assertFalse(result.isDuplicate());

        List<Long> rejected = rejectedRowIds();
        long internalId = rejected.get(rejected.size() - 1);

        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                """
                SELECT status = 'REJECTED'
                   AND transaction_id IS NULL
                   AND processed_at IS NOT NULL
                   AND source_account_id IS NULL
                   AND destination_account_id IS NULL
                FROM transactions WHERE id = ?
                """,
                Boolean.class, internalId));

        Map<String, Object> failure = jdbcTemplate.queryForMap(
                "SELECT error_category, failure_reason "
                        + "FROM failed_transactions WHERE transaction_id = ?",
                internalId);

        assertEquals(expectedCategory.name(), failure.get("error_category"));
        assertTrue(((String) failure.get("failure_reason"))
                .contains(expectedRawId));

        assertEquals(List.of("REJECTED"), jdbcTemplate.queryForList(
                "SELECT result FROM transaction_audit WHERE transaction_id = ?",
                String.class, internalId));
    }

    private Map<String, Object> rejectedRow() {

        List<Long> rejected = rejectedRowIds();
        assertEquals(1, rejected.size());

        return jdbcTemplate.queryForMap(
                "SELECT * FROM transactions WHERE id = ?", rejected.get(0));
    }
}
