package com.banking.transaction.benchmark;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Small end-to-end benchmark run against banking_benchmark_db.
 *
 * <p>Runs only when BANKING_BENCHMARK_DB_PASSWORD is set. Elsewhere it
 * is reported as skipped, never as passed. The benchmark database is
 * reset by design; development and test data are never touched.
 */
@SpringBootTest
@ActiveProfiles("benchmark")
@EnabledIfEnvironmentVariable(named = "BANKING_BENCHMARK_DB_PASSWORD",
        matches = ".+")
class BenchmarkRunnerIntegrationTest {

    @Autowired
    private BenchmarkRunner runner;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ApplicationContext context;

    private static BenchmarkSettings small() {
        return new BenchmarkSettings(7L, 2_000, List.of(1, 4), 100,
                50, 2, new BigDecimal("5000.00"), 0, 300);
    }

    @Test
    void shouldConnectToBenchmarkDatabaseOnly() {

        assertEquals("banking_benchmark_db", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));
        assertEquals("banking_benchmark_user", jdbcTemplate.queryForObject(
                "SELECT current_user", String.class));
        assertTrue(context.getBeansOfType(BenchmarkCommand.class).isEmpty(),
                "BenchmarkCommand must not run without benchmark.run=true");
    }

    @Test
    void shouldRunCorrectlyAndProduceConsistentCounts() throws Exception {

        BenchmarkResult result = runner.runOnce(small(), 4);

        assertTrue(result.correct(), "Correctness checks failed: " + result);
        assertEquals(2_000, result.requests());
        assertEquals(0, result.executionErrors());
        assertTrue(result.responseSuccess() > 0);
        assertTrue(result.responseFailed() > 0);
        assertTrue(result.responseRejected() > 0);
        assertTrue(result.responseDuplicates() > 0);
        assertTrue(result.elapsedNanos() > 0);

        // Database rows: every non-duplicate request created exactly one
        // row (validation rejections create a NULL-ID REJECTED row).
        assertEquals(result.requests() - result.responseDuplicates(),
                result.dbSuccess() + result.dbFailed() + result.dbRejected());
    }

    @Test
    void shouldResetToIdenticalStateBetweenRuns() throws Exception {

        runner.runOnce(small(), 1);
        BenchmarkResult second = runner.runOnce(small(), 4);

        // After reset only the second run's rows exist.
        Long transactions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions", Long.class);
        assertEquals(second.dbSuccess() + second.dbFailed()
                + second.dbRejected(), transactions);

        assertEquals(0, new BigDecimal("250000.00")
                .compareTo(second.initialTotal()),
                "50 accounts x 5000.00 must be the starting total");
    }
}
