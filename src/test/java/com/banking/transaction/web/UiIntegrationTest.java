package com.banking.transaction.web;

import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UI operations and queries against the real banking_benchmark_db
 * (ADR-024).
 *
 * <p>Runs only when BANKING_BENCHMARK_DB_PASSWORD is set; elsewhere it
 * is reported as skipped. The benchmark database is reset by design.
 */
@SpringBootTest(properties = "benchmark.warmup-requests=100")
@ActiveProfiles("ui")
@EnabledIfEnvironmentVariable(named = "BANKING_BENCHMARK_DB_PASSWORD",
        matches = ".+")
class UiIntegrationTest {

    @Autowired
    private UiOperations operations;

    @Autowired
    private DashboardQueries queries;

    @Autowired
    private ReportQueries reports;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldUseBenchmarkDatabaseOnly() {

        assertEquals("banking_benchmark_db", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));
    }

    @Test
    void concurrentWithdrawalsShouldLetExactlyOneSucceed() {

        for (int run = 0; run < 5; run++) {
            Map<String, Object> result = operations.concurrentWithdrawals();

            assertEquals(Boolean.TRUE, result.get("exactlyOneSucceeded"),
                    "Run " + run + ": " + result);
            BigDecimal finalBalance = (BigDecimal) result.get("finalBalance");
            assertTrue(finalBalance.compareTo(new BigDecimal("3000.00")) == 0
                            || finalBalance.compareTo(new BigDecimal("5000.00")) == 0,
                    "Final balance must be 10,000 minus the one successful "
                            + "withdrawal, was " + finalBalance);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rows =
                    (List<Map<String, Object>>) result.get("results");
            assertEquals(2, rows.size());
            assertNotEquals(rows.get(0).get("thread"), rows.get(1).get("thread"),
                    "The withdrawals must run on two different worker threads");
            for (Map<String, Object> row : rows) {
                if (row.get("status") != TransactionStatus.SUCCESS) {
                    assertEquals(TransactionStatus.FAILED, row.get("status"));
                    assertEquals("INSUFFICIENT_BALANCE",
                            String.valueOf(row.get("errorCategory")));
                }
            }
        }
    }

    @Test
    void simulationQueriesAndReportsShouldAgree() throws Exception {

        Map<String, Object> run = simulate(1_000, 4).get(0);
        assertEquals(Boolean.TRUE, run.get("correct"), run.toString());

        Map<String, Object> summary = queries.summary();
        @SuppressWarnings("unchecked")
        Map<String, Long> byStatus =
                (Map<String, Long>) summary.get("transactions_by_status");
        assertTrue(byStatus.get("SUCCESS") > 0);
        assertEquals(((Number) summary.get("transactions")).longValue(),
                byStatus.get("SUCCESS") + byStatus.get("FAILED")
                        + byStatus.get("REJECTED") + byStatus.get("PROCESSING"));
        assertEquals(0L, byStatus.get("PROCESSING"));
        assertEquals(0L, ((Number) summary.get("negative_balances")).longValue());
        assertEquals(1_000L, ((Number) summary.get("accounts")).longValue());

        // Account and status filters
        String account = queries.accounts("bmk0001").get(0)
                .get("account_number").toString();
        assertTrue(account.startsWith("BMK0001"), "prefix is case-insensitive");
        for (Map<String, Object> row : queries.transactions("SUCCESS", account)) {
            assertEquals("SUCCESS", row.get("status"));
            assertTrue(account.equals(row.get("source_account"))
                    || account.equals(row.get("destination_account")));
        }
        assertThrows(IllegalArgumentException.class,
                () -> queries.transactions("DONE", null));

        // Every report runs on real data with the converted SQL
        long customerId = ((Number) queries.accounts("").get(0)
                .get("customer_id")).longValue();
        for (String name : ReportQueries.ORDER) {
            assertNotNull(reports.run(name, Map.of(
                    "customer_id", String.valueOf(customerId),
                    "min_transactions", "1")), name);
        }
        assertFalse(reports.run("customer_history",
                Map.of("customer_id", String.valueOf(customerId))).isEmpty());
        assertFalse(reports.run("top_accounts_by_volume", Map.of()).isEmpty());
    }

    @Test
    void simulationShouldCompareWorkerCountsInTheBackground() throws Exception {

        Map<String, Object> started =
                operations.startSimulation(1_500, List.of(4, 1, 4));
        assertEquals("RUNNING", started.get("status"));
        assertEquals(List.of(1, 4), started.get("workers"),
                "Worker counts are de-duplicated and sorted");

        // While it runs, every other change is refused, not queued.
        assertThrows(OperationBusyException.class,
                () -> operations.startSimulation(100, List.of(1)));
        assertThrows(OperationBusyException.class,
                () -> operations.concurrentWithdrawals());

        Map<String, Object> done = awaitSimulation();
        assertEquals("COMPLETED", done.get("status"), done.toString());
        assertEquals(Boolean.TRUE, done.get("allCorrect"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> runs =
                (List<Map<String, Object>>) done.get("runs");
        assertEquals(2, runs.size());
        assertEquals(1, runs.get(0).get("workers"));
        assertEquals(4, runs.get(1).get("workers"));
        // Same seed and starting state: the same workload in every run.
        // Exact SUCCESS/REJECTED counts may differ by a few: a duplicate
        // that arrives while its original is still PROCESSING is
        // REJECTED instead of replayed, which happens more often with
        // more workers. Every request is still answered exactly once.
        for (Map<String, Object> run : runs) {
            assertEquals(Boolean.TRUE, run.get("correct"), run.toString());
            assertEquals(1_500L, ((Number) run.get("success")).longValue()
                    + ((Number) run.get("failed")).longValue()
                    + ((Number) run.get("rejected")).longValue());
        }
        assertEquals(runs.get(0).get("duplicates"), runs.get(1).get("duplicates"),
                "The same seeded workload contains the same duplicates");

        // The permit was released: a new operation is accepted.
        assertEquals(Boolean.TRUE,
                operations.concurrentWithdrawals().get("exactlyOneSucceeded"));
    }

    @Test
    void simulationShouldRejectInvalidSettings() {

        assertThrows(IllegalArgumentException.class,
                () -> operations.startSimulation(50_001, List.of(1)));
        assertThrows(IllegalArgumentException.class,
                () -> operations.startSimulation(100, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> operations.startSimulation(100, List.of(0)));
        assertThrows(IllegalArgumentException.class,
                () -> operations.startSimulation(100, List.of(21)));
    }

    /** Runs a simulation and waits for it; returns its runs. */
    private List<Map<String, Object>> simulate(int requests, int workers)
            throws Exception {
        operations.startSimulation(requests, List.of(workers));
        Map<String, Object> done = awaitSimulation();
        assertEquals("COMPLETED", done.get("status"), done.toString());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> runs =
                (List<Map<String, Object>>) done.get("runs");
        return runs;
    }

    private Map<String, Object> awaitSimulation() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 120_000;
        while (System.currentTimeMillis() < deadline) {
            Map<String, Object> status = operations.simulationStatus();
            if (!"RUNNING".equals(status.get("status"))) {
                return status;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Simulation did not finish within 120 s");
    }

    @Test
    void manualTransactionShouldUseServiceLayerAndBeIdempotent() throws Exception {

        simulate(200, 2);
        String source = queries.accounts("BMK0000").stream()
                .filter(a -> "ACTIVE".equals(a.get("status")))
                .findFirst().orElseThrow().get("account_number").toString();
        BigDecimal before = queries.balanceOf(source);

        TransactionRequest request = new TransactionRequest(
                "UI-TEST-" + System.nanoTime(), "WITHDRAWAL", source, null,
                "125.50", "BRANCH");
        TransactionResult first = operations.submit(request);
        TransactionResult repeat = operations.submit(request);

        assertEquals(TransactionStatus.SUCCESS, first.getStatus());
        assertEquals(TransactionStatus.SUCCESS, repeat.getStatus());
        assertTrue(repeat.isDuplicate(), "The repeat must be a replay");
        assertEquals(0, before.subtract(new BigDecimal("125.50"))
                        .compareTo(queries.balanceOf(source)),
                "The money must move exactly once");
    }
}
