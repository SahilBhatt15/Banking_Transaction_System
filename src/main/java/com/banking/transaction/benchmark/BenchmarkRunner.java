package com.banking.transaction.benchmark;

import com.banking.transaction.concurrency.TransactionExecutor;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.service.TransactionProcessingService;
import com.banking.transaction.simulator.SimulatedWorkload;
import com.banking.transaction.simulator.TransactionSimulator;
import com.banking.transaction.simulator.WorkloadConfig;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Runs benchmark sessions against banking_benchmark_db.
 *
 * <p>For each worker count, the runner:
 * <ol>
 *   <li>resets the database to the same starting state;</li>
 *   <li>generates the same seeded workload (outside the timer);</li>
 *   <li>times from the first submit until every request has
 *       completed;</li>
 *   <li>checks correctness: money conservation, no negative
 *       balances, no PROCESSING rows, one response per request.</li>
 * </ol>
 */
@Component
@Profile("benchmark")
public class BenchmarkRunner {

    private static final Logger log =
            LoggerFactory.getLogger(BenchmarkRunner.class);

    private static final String ID_PREFIX = "BMK-";

    private final TransactionProcessingService processingService;
    private final BenchmarkDataManager dataManager;
    private final TransactionSimulator simulator = new TransactionSimulator();

    public BenchmarkRunner(TransactionProcessingService processingService,
                           BenchmarkDataManager dataManager) {
        this.processingService = processingService;
        this.dataManager = dataManager;
    }

    /**
     * Runs a small untimed workload so that JIT compilation, connection
     * pool warm-up and PostgreSQL caches do not penalize the first
     * measured run.
     */
    public void warmUp(BenchmarkSettings settings) throws Exception {

        if (settings.warmupRequests() == 0) {
            return;
        }

        int workers = settings.workerCounts().stream()
                .mapToInt(Integer::intValue).max().orElse(1);

        BenchmarkSettings warmup = new BenchmarkSettings(
                settings.seed() + 1, settings.warmupRequests(),
                List.of(workers), settings.queueCapacity(),
                settings.accounts(), settings.inactiveAccounts(),
                settings.initialBalance(), 0, settings.runTimeoutSeconds());

        BenchmarkResult result = runOnce(warmup, workers);
        log.info("event=BENCHMARK_WARMUP requests={} workers={} "
                        + "elapsedMs={} correct={}",
                result.requests(), workers,
                result.elapsedNanos() / 1_000_000, result.correct());
    }

    public List<BenchmarkResult> runSession(BenchmarkSettings settings)
            throws Exception {

        warmUp(settings);

        List<BenchmarkResult> results = new ArrayList<>();
        for (int workers : settings.workerCounts()) {
            results.add(runOnce(settings, workers));
        }
        return results;
    }

    public BenchmarkResult runOnce(BenchmarkSettings settings, int workers)
            throws Exception {

        List<String> accounts = dataManager.resetAndSeed(
                settings.accounts(), settings.inactiveAccounts(),
                settings.initialBalance());
        BigDecimal initialTotal = dataManager.totalBalance();

        SimulatedWorkload workload = simulator.generate(
                WorkloadConfig.defaults(settings.seed(), settings.requests()),
                accounts, ID_PREFIX);

        List<Future<TransactionResult>> futures =
                new ArrayList<>(workload.size());

        long start;
        long elapsed;

        TransactionExecutor executor = new TransactionExecutor(
                processingService::processRequest,
                workers, settings.queueCapacity());

        try {
            start = System.nanoTime();
            for (TransactionRequest request : workload.getRequests()) {
                futures.add(executor.submit(request));
            }
            boolean finished = executor.shutdownAndAwait(
                    settings.runTimeoutSeconds(), TimeUnit.SECONDS);
            elapsed = System.nanoTime() - start;

            if (!finished) {
                throw new IllegalStateException("Benchmark run with "
                        + workers + " workers did not finish within "
                        + settings.runTimeoutSeconds() + " seconds");
            }

        } finally {
            // Normal path: already shut down. On failure: stop accepting.
            executor.shutdownAndAwait(settings.runTimeoutSeconds(),
                    TimeUnit.SECONDS);
        }

        long success = 0;
        long failed = 0;
        long rejected = 0;
        long duplicates = 0;
        long errors = 0;

        for (Future<TransactionResult> future : futures) {
            try {
                TransactionResult result = future.get();
                switch (result.getStatus()) {
                    case SUCCESS -> success++;
                    case FAILED -> failed++;
                    case REJECTED -> rejected++;
                    default -> errors++;
                }
                if (result.isDuplicate()) {
                    duplicates++;
                }
            } catch (ExecutionException exception) {
                errors++;
                log.error("event=BENCHMARK_TASK_ERROR workers={}",
                        workers, exception.getCause());
            }
        }

        BigDecimal expectedFinal = initialTotal
                .add(dataManager.successfulAmount("DEPOSIT"))
                .subtract(dataManager.successfulAmount("WITHDRAWAL"));

        BenchmarkResult result = new BenchmarkResult(
                workers, workload.size(), elapsed,
                success, failed, rejected, duplicates, errors,
                dataManager.countByStatus("SUCCESS"),
                dataManager.countByStatus("FAILED"),
                dataManager.countByStatus("REJECTED"),
                dataManager.countByStatus("PROCESSING"),
                initialTotal, dataManager.totalBalance(), expectedFinal,
                dataManager.negativeBalanceCount());

        log.info("event=BENCHMARK_RUN workers={} requests={} elapsedMs={} "
                        + "tps={} success={} failed={} rejected={} "
                        + "duplicates={} errors={} correct={}",
                workers, result.requests(), elapsed / 1_000_000,
                String.format("%.1f", result.transactionsPerSecond()),
                success, failed, rejected, duplicates, errors,
                result.correct());

        return result;
    }
}
