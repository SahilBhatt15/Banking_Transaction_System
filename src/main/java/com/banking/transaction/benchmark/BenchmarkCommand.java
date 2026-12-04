package com.banking.transaction.benchmark;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Command-line entry point for a benchmark session. It runs only in the
 * benchmark profile and only when benchmark.run=true is passed, so a
 * normal application start never runs a benchmark.
 *
 * <pre>
 * mvn spring-boot:run "-Dspring-boot.run.profiles=benchmark"
 *     "-Dspring-boot.run.arguments=--benchmark.run=true"
 * </pre>
 */
@Component
@Profile("benchmark")
@ConditionalOnProperty(name = "benchmark.run", havingValue = "true")
public class BenchmarkCommand implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(BenchmarkCommand.class);

    private final BenchmarkRunner runner;
    private final JdbcTemplate jdbcTemplate;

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
    @Value("${benchmark.output-dir}")
    private String outputDir;
    @Value("${spring.datasource.hikari.maximum-pool-size}")
    private int poolSize;

    public BenchmarkCommand(BenchmarkRunner runner,
                            JdbcTemplate jdbcTemplate) {
        this.runner = runner;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {

        BenchmarkSettings settings = new BenchmarkSettings(
                seed, requests, workers, queueCapacity, accounts,
                inactiveAccounts, initialBalance, warmupRequests,
                runTimeoutSeconds);

        log.info("event=BENCHMARK_SESSION_START settings={}", settings);

        List<BenchmarkResult> results = runner.runSession(settings);

        OffsetDateTime now = OffsetDateTime.now();
        BenchmarkReportWriter writer = new BenchmarkReportWriter();
        String report = writer.format(
                now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                environment(jdbcTemplate, poolSize), settings, results);

        Path file = writer.write(Path.of(outputDir),
                "benchmark-" + now.format(
                        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                        + ".md",
                report);

        boolean allCorrect =
                results.stream().allMatch(BenchmarkResult::correct);

        log.info("event=BENCHMARK_SESSION_END report={} allCorrect={}",
                file.toAbsolutePath(), allCorrect);

        if (!allCorrect) {
            throw new IllegalStateException(
                    "Benchmark correctness check failed; see " + file);
        }
    }

    /**
     * Describes the measurement environment for the report. Shared with
     * WorkerComparisonPerformanceTest.
     */
    static Map<String, String> environment(JdbcTemplate jdbcTemplate,
                                           int poolSize) {

        Map<String, String> env = new LinkedHashMap<>();
        env.put("Java", System.getProperty("java.vendor") + " "
                + System.getProperty("java.version"));
        env.put("OS", System.getProperty("os.name") + " "
                + System.getProperty("os.version"));
        env.put("Logical processors",
                String.valueOf(Runtime.getRuntime().availableProcessors()));
        env.put("Max heap (MB)", String.valueOf(
                Runtime.getRuntime().maxMemory() / (1024 * 1024)));
        env.put("Database", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));
        env.put("PostgreSQL", jdbcTemplate.queryForObject(
                "SHOW server_version", String.class));
        env.put("HikariCP maximum pool size", String.valueOf(poolSize));
        env.put("Isolation level", "READ COMMITTED");
        env.put("Per-transaction logging",
                "ERROR level only; all outcomes recorded in database tables");
        return env;
    }
}
