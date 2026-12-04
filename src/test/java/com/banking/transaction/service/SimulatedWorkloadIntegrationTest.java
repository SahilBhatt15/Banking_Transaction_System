package com.banking.transaction.service;

import com.banking.transaction.concurrency.TransactionExecutor;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.simulator.RequestKind;
import com.banking.transaction.simulator.SimulatedWorkload;
import com.banking.transaction.simulator.TransactionSimulator;
import com.banking.transaction.simulator.WorkloadConfig;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs a simulated mixed workload through the bounded executor against
 * PostgreSQL, then audits the money.
 *
 * <p>Invariant: final total balance = initial total + successful
 * deposits - successful withdrawals. Transfers move money between
 * accounts but do not change the total. No balance may be negative,
 * and no transaction may remain PROCESSING.
 */
class SimulatedWorkloadIntegrationTest
        extends ProcessingIntegrationTestSupport {

    private static final int ACCOUNTS = 8;
    private static final int REQUESTS = 1_500;

    @Test
    void shouldConserveMoneyAcrossSimulatedConcurrentWorkload()
            throws Exception {

        List<String> accounts = new ArrayList<>();
        for (int i = 0; i < ACCOUNTS; i++) {
            // Two inactive accounts exercise the ACCOUNT_INACTIVE path.
            accounts.add(createAccount("S" + i, "2000.00",
                    i < 2 ? "INACTIVE" : "ACTIVE"));
        }
        BigDecimal initialTotal = totalBalance();

        // Small amounts relative to balances give a realistic mix of
        // successes and insufficient-balance failures.
        WorkloadConfig config = new WorkloadConfig(20261204L, REQUESTS,
                30, 30, 40, 0.03, 0.03, 0.02,
                new BigDecimal("1.00"), new BigDecimal("900.00"));

        SimulatedWorkload workload = new TransactionSimulator()
                .generate(config, accounts, txPrefix() + "SIM-");

        List<Future<TransactionResult>> futures = new ArrayList<>();
        try (TransactionExecutor executor = new TransactionExecutor(
                processingService::processRequest, 8, 50)) {
            for (var request : workload.getRequests()) {
                futures.add(executor.submit(request));
            }
            assertTrue(executor.shutdownAndAwait(120, TimeUnit.SECONDS));
        }

        // Every request produced a result; INVALID kinds were REJECTED.
        for (int i = 0; i < futures.size(); i++) {
            TransactionResult result = futures.get(i).get();
            assertNotNull(result.getStatus());
            if (workload.kindOf(i) == RequestKind.INVALID) {
                assertEquals(TransactionStatus.REJECTED, result.getStatus());
            }
            if (workload.kindOf(i) == RequestKind.UNKNOWN_ACCOUNT) {
                // A later duplicate of this request may run concurrently
                // and claim the ID first. The original then sees a
                // duplicate result, which is also correct.
                assertTrue(result.getStatus() == TransactionStatus.FAILED
                                || result.isDuplicate(),
                        "Unknown account must fail: " + result.getStatus());
            }
        }

        // Money conservation.
        BigDecimal deposited = successfulSum("DEPOSIT");
        BigDecimal withdrawn = successfulSum("WITHDRAWAL");

        assertEquals(0, initialTotal.add(deposited).subtract(withdrawn)
                        .compareTo(totalBalance()),
                "Money was created or destroyed");

        // No negative balances. Inactive accounts were never changed.
        for (int i = 0; i < ACCOUNTS; i++) {
            assertTrue(balanceOf(accounts.get(i)).signum() >= 0);
            if (i < 2) {
                assertBalance(accounts.get(i), "2000.00");
            }
        }

        // No transaction is left PROCESSING.
        assertEquals(0L, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions "
                        + "WHERE transaction_id LIKE ? AND status = 'PROCESSING'",
                Long.class, txPrefix() + "%"));

        // The workload must exercise both success and failure paths.
        Map<String, Long> byStatus = statusCounts();
        assertTrue(byStatus.getOrDefault("SUCCESS", 0L) > 0);
        assertTrue(byStatus.getOrDefault("FAILED", 0L) > 0);
    }

    private BigDecimal totalBalance() {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(balance), 0) FROM accounts "
                        + "WHERE customer_id = ?",
                BigDecimal.class, customerId);
    }

    private BigDecimal successfulSum(String type) {
        return jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(amount), 0) FROM transactions
                WHERE transaction_id LIKE ?
                  AND status = 'SUCCESS'
                  AND transaction_type = ?
                """,
                BigDecimal.class, txPrefix() + "%", type);
    }

    private Map<String, Long> statusCounts() {
        Map<String, Long> counts = new java.util.HashMap<>();
        jdbcTemplate.query(
                "SELECT status, COUNT(*) AS n FROM transactions "
                        + "WHERE transaction_id LIKE ? GROUP BY status",
                rs -> {
                    counts.put(rs.getString("status"), rs.getLong("n"));
                },
                txPrefix() + "%");
        return counts;
    }
}
