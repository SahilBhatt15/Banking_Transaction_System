package com.banking.transaction.benchmark;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The 1/5/10/20-worker performance comparison as a repeatable automated
 * test (ADR-026).
 *
 * <p>Uses the same settings as the benchmark command
 * (application-benchmark.properties): 50,000 seeded requests per run,
 * with 1, 5, 10 and 20 workers, each from the same reset starting
 * state. Takes about three minutes, so it is excluded from the default
 * {@code mvn test} and runs with:
 *
 * <pre>mvn test -Pperformance</pre>
 *
 * <p>Correctness is asserted for every run. Throughput depends on the
 * machine, so the only performance assertion is that parallel
 * processing is faster than one worker; the measured figures are
 * written to a Markdown report. Runs only when
 * BANKING_BENCHMARK_DB_PASSWORD is set, and resets
 * banking_benchmark_db by design.
 */
@Tag("performance")
@SpringBootTest
@ActiveProfiles("benchmark")
@EnabledIfEnvironmentVariable(named = "BANKING_BENCHMARK_DB_PASSWORD",
        matches = ".+")
class WorkerComparisonPerformanceTest {

    @Autowired
    private BenchmarkRunner runner;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${benchmark.seed}")
    private long seed;
    @Value("${benchmark.requests}")
    private int requests;
    @Value("${benchmark.workers}")
    private List<Integer> workers;
    @Value("${benchmark.queue-capacity}")
    private int queueCapacity;
    @Value("${benchmark.accounts}")
    private int accounts;
    @Value("${benchmark.inactive-accounts}")
    private int inactiveAccounts;
    @Value("${benchmark.initial-balance}")
    private BigDecimal initialBalance;
    @Value("${benchmark.warmup-requests}")
    private int warmupRequests;
    @Value("${benchmark.run-timeout-seconds}")
    private long runTimeoutSeconds;
    @Value("${spring.datasource.hikari.maximum-pool-size}")
    private int poolSize;
    @Value("${benchmark.test-output-dir:target/performance-results}")
    private String outputDir;

    @Test
    void shouldCompareWorkerCountsCorrectly() throws Exception {

        BenchmarkSettings settings = new BenchmarkSettings(
                seed, requests, workers, queueCapacity, accounts,
                inactiveAccounts, initialBalance, warmupRequests,
                runTimeoutSeconds);

        List<BenchmarkResult> results = runner.runSession(settings);

        // Write the report first, so a failing run can still be inspected.
        OffsetDateTime now = OffsetDateTime.now();
        BenchmarkReportWriter writer = new BenchmarkReportWriter();
        Path report = writer.write(Path.of(outputDir),
                "performance-" + now.format(
                        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".md",
                writer.format(now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        BenchmarkCommand.environment(jdbcTemplate, poolSize),
                        settings, results));
        System.out.println("Performance report: " + report.toAbsolutePath());

        assertEquals(workers, results.stream()
                .map(BenchmarkResult::workers).toList(),
                "One run per configured worker count, in order");

        BenchmarkResult first = results.get(0);
        for (BenchmarkResult run : results) {
            String label = run.workers() + " workers";

            // Money conserved, no negative balance, no PROCESSING row.
            assertTrue(run.correct(), label + ": " + run);
            assertEquals(requests, run.requests(), label);
            assertEquals(0, run.executionErrors(), label);

            // Every request is answered exactly once. SUCCESS and REJECTED
            // may shift by a few between runs: a duplicate that arrives
            // while its original is PROCESSING is rejected (ADR-018).
            assertEquals(requests, run.responseSuccess()
                    + run.responseFailed() + run.responseRejected(), label);

            // The same seeded workload in every run.
            assertEquals(first.responseDuplicates(), run.responseDuplicates(),
                    label + ": duplicate requests in the workload");
            assertEquals(0, first.initialTotal().compareTo(run.initialTotal()),
                    label + ": same starting state");
        }

        BenchmarkResult last = results.get(results.size() - 1);
        assertTrue(last.transactionsPerSecond() > first.transactionsPerSecond(),
                String.format("%d workers (%.1f TPS) must be faster than "
                                + "%d worker (%.1f TPS)",
                        last.workers(), last.transactionsPerSecond(),
                        first.workers(), first.transactionsPerSecond()));
    }
}
