package com.banking.transaction.service;

import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RISK-005: completion timestamps must record when the work happened,
 * not when its database transaction started.
 *
 * <p>In PostgreSQL, CURRENT_TIMESTAMP is the transaction start time.
 * A deposit that waits for a row lock would therefore record a
 * processed_at from before the wait. The test holds the account lock
 * from another connection, so the deposit must wait.
 */
class CompletionTimestampTest extends ProcessingIntegrationTestSupport {

    private static final long LOCK_HOLD_MS = 600;
    private static final double MIN_EXPECTED_GAP_MS = 500;

    @Test
    void processedAtShouldBeRecordedAfterLockWait() throws Exception {

        String account = createAccount("TS1", "100.00", "ACTIVE");

        ExecutorService executor = Executors.newSingleThreadExecutor();

        try (Connection blocker = jdbcTemplate.getDataSource().getConnection()) {

            blocker.setAutoCommit(false);
            try (PreparedStatement lock = blocker.prepareStatement(
                    "SELECT account_id FROM accounts "
                            + "WHERE account_number = ? FOR UPDATE")) {
                lock.setString(1, account);
                try (ResultSet rs = lock.executeQuery()) {
                    assertTrue(rs.next());
                }
            }

            Future<TransactionResult> deposit = executor.submit(() ->
                    processingService.process(deposit("D1", account, "5.00")));

            Thread.sleep(LOCK_HOLD_MS);
            assertFalse(deposit.isDone(), "Deposit should wait for the lock");

            blocker.commit();

            assertEquals(TransactionStatus.SUCCESS,
                    deposit.get(30, TimeUnit.SECONDS).getStatus());

        } finally {
            executor.shutdownNow();
        }

        Double processedGapMs = jdbcTemplate.queryForObject(
                """
                SELECT EXTRACT(EPOCH FROM (processed_at - created_at)) * 1000
                FROM transactions WHERE transaction_id = ?
                """,
                Double.class, txId("D1"));

        Double updatedGapMs = jdbcTemplate.queryForObject(
                """
                SELECT EXTRACT(EPOCH FROM (a.updated_at - t.created_at)) * 1000
                FROM accounts a, transactions t
                WHERE a.account_number = ? AND t.transaction_id = ?
                """,
                Double.class, account, txId("D1"));

        assertTrue(processedGapMs >= MIN_EXPECTED_GAP_MS,
                "processed_at must be after the lock wait; gap was "
                        + processedGapMs + " ms");
        assertTrue(updatedGapMs >= MIN_EXPECTED_GAP_MS,
                "accounts.updated_at must be after the lock wait; gap was "
                        + updatedGapMs + " ms");
    }
}
