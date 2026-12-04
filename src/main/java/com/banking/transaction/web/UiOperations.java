package com.banking.transaction.web;

import com.banking.transaction.benchmark.BenchmarkDataManager;
import com.banking.transaction.benchmark.BenchmarkResult;
import com.banking.transaction.benchmark.BenchmarkRunner;
import com.banking.transaction.benchmark.BenchmarkSettings;
import com.banking.transaction.concurrency.TransactionExecutor;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.service.TransactionProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.annotation.PreDestroy;

/**
 * Operations started from the UI that change data (ADR-024).
 *
 * <p>All of them run on banking_benchmark_db and share one lock:
 * <ul>
 *   <li>a simulation resets the database and checks money
 *       conservation, so no other change may run at the same time;</li>
 *   <li>a second request while one is running gets HTTP 409 instead of
 *       waiting.</li>
 * </ul>
 * The UI never bypasses the service layer: every transaction goes
 * through TransactionProcessingService, with the same validation,
 * idempotency, locking and audit as the tests and the benchmark.
 */
@Component
@Profile("ui")
public class UiOperations {

    private static final Logger log =
            LoggerFactory.getLogger(UiOperations.class);

    static final BigDecimal DEMO_BALANCE = new BigDecimal("10000.00");
    static final BigDecimal DEMO_FIRST = new BigDecimal("7000.00");
    static final BigDecimal DEMO_SECOND = new BigDecimal("5000.00");

    private static final String DEMO_EMAIL = "concurrency-demo@example.test";
    private static final DateTimeFormatter DEMO_SUFFIX =
            DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");

    /**
     * One permit for all operations that change data. A semaphore, not
     * a lock, because a background simulation releases it from its own
     * thread.
     */
    private final Semaphore permit = new Semaphore(1);

    private final ExecutorService simulationExecutor =
            Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(runnable, "ui-simulation");
                thread.setDaemon(true);
                return thread;
            });

    private volatile SimulationJob currentJob;
    private final AtomicLong lastDemoMillis = new AtomicLong();

    private final TransactionProcessingService processingService;
    private final BenchmarkRunner benchmarkRunner;
    private final BenchmarkDataManager dataManager;
    private final JdbcTemplate jdbcTemplate;

    @Value("${benchmark.seed}")
    private long seed;
    @Value("${benchmark.queue-capacity}")
    private int queueCapacity;
    @Value("${benchmark.accounts}")
    private int accounts;
    @Value("${benchmark.inactive-accounts}")
    private int inactiveAccounts;
    @Value("${benchmark.initial-balance}")
    private BigDecimal initialBalance;
    @Value("${benchmark.run-timeout-seconds}")
    private long runTimeoutSeconds;
    @Value("${benchmark.warmup-requests}")
    private int warmupRequests;
    @Value("${ui.simulation.max-requests}")
    private int maxRequests;
    @Value("${ui.simulation.max-workers}")
    private int maxWorkers;

    public UiOperations(TransactionProcessingService processingService,
                        BenchmarkRunner benchmarkRunner,
                        BenchmarkDataManager dataManager,
                        JdbcTemplate jdbcTemplate) {
        this.processingService = processingService;
        this.benchmarkRunner = benchmarkRunner;
        this.dataManager = dataManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Processes one transaction entered in the UI. */
    public TransactionResult submit(TransactionRequest request) {
        return locked(() -> processingService.processRequest(request));
    }

    /**
     * Starts a simulation in the background and returns at once.
     *
     * <p>Same procedure as the benchmark command (ADR-017): a warm-up,
     * then for each worker count the database is reset to the same
     * state and the same seeded workload is processed and checked.
     * Progress is read with {@link #simulationStatus()}.
     *
     * @param requests requests per run
     * @param workers  worker counts to compare, e.g. 1, 5, 10, 20
     * @throws OperationBusyException if another operation is running
     */
    public Map<String, Object> startSimulation(int requests,
                                               List<Integer> workers) {
        if (requests < 1 || requests > maxRequests) {
            throw new IllegalArgumentException(
                    "requests must be between 1 and " + maxRequests);
        }
        if (workers == null || workers.isEmpty()
                || workers.stream().anyMatch(
                        w -> w == null || w < 1 || w > maxWorkers)) {
            throw new IllegalArgumentException(
                    "choose worker counts between 1 and " + maxWorkers);
        }
        List<Integer> workerCounts =
                workers.stream().distinct().sorted().toList();
        BenchmarkSettings settings = new BenchmarkSettings(
                seed, requests, workerCounts, queueCapacity, accounts,
                inactiveAccounts, initialBalance, warmupRequests,
                runTimeoutSeconds);

        if (!permit.tryAcquire()) {
            throw new OperationBusyException();
        }
        SimulationJob job = new SimulationJob(requests, workerCounts);
        try {
            simulationExecutor.execute(() -> runSimulation(job, settings));
        } catch (RuntimeException exception) {
            permit.release();
            throw exception;
        }
        currentJob = job;
        return job.snapshot();
    }

    /** Progress and results of the latest simulation. */
    public Map<String, Object> simulationStatus() {
        SimulationJob job = currentJob;
        return job == null ? Map.of("status", "IDLE") : job.snapshot();
    }

    private void runSimulation(SimulationJob job, BenchmarkSettings settings) {
        try {
            if (settings.warmupRequests() > 0) {
                job.phase("Warm-up: " + settings.warmupRequests()
                        + " requests (not measured)");
                benchmarkRunner.warmUp(settings);
            }
            List<Integer> workerCounts = settings.workerCounts();
            for (int i = 0; i < workerCounts.size(); i++) {
                int workers = workerCounts.get(i);
                job.phase("Run " + (i + 1) + " of " + workerCounts.size()
                        + ": " + settings.requests() + " requests with "
                        + workers + " worker thread(s)");
                BenchmarkResult result =
                        benchmarkRunner.runOnce(settings, workers);
                log.info("event=UI_SIMULATION_RUN requests={} workers={} "
                                + "correct={}",
                        settings.requests(), workers, result.correct());
                job.addRun(toMap(result));
            }
            job.complete();
        } catch (Exception exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("event=UI_SIMULATION_ERROR", exception);
            job.fail("The simulation stopped with an error; "
                    + "see the application log");
        } finally {
            permit.release();
        }
    }

    @PreDestroy
    void shutdown() {
        simulationExecutor.shutdownNow();
    }

    /**
     * The mandatory scenario: an account holds 10,000; withdrawals of
     * 7,000 and 5,000 are released at the same moment on two worker
     * threads. Exactly one may succeed.
     */
    public Map<String, Object> concurrentWithdrawals() {
        return locked(() -> {
            dataManager.requireBenchmarkDatabase();
            String accountNumber = createDemoAccount();

            List<TransactionRequest> requests = List.of(
                    withdrawal(accountNumber, "A", DEMO_FIRST, "ATM"),
                    withdrawal(accountNumber, "B", DEMO_SECOND,
                            "MOBILE_BANKING"));

            // Both workers wait at the gate, so neither request can
            // start before the other has been handed to its thread.
            CountDownLatch ready = new CountDownLatch(requests.size());
            CountDownLatch gate = new CountDownLatch(1);
            TransactionExecutor executor = new TransactionExecutor(
                    request -> {
                        ready.countDown();
                        awaitGate(gate);
                        return processingService.processRequest(request);
                    },
                    requests.size(), requests.size());

            List<Future<TransactionResult>> futures = new ArrayList<>();
            try {
                for (TransactionRequest request : requests) {
                    futures.add(executor.submit(request));
                }
                if (!ready.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Workers did not start");
                }
                gate.countDown();
            } finally {
                gate.countDown();
                executor.shutdownAndAwait(30, TimeUnit.SECONDS);
            }

            Map<String, String> threads = workerThreads(requests);
            List<Map<String, Object>> outcomes = new ArrayList<>();
            int successes = 0;
            for (int i = 0; i < requests.size(); i++) {
                TransactionResult result = futures.get(i).get();
                if (result.isSuccessful()) {
                    successes++;
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("transactionId", result.getTransactionId());
                row.put("amount", requests.get(i).getAmount());
                row.put("status", result.getStatus());
                row.put("errorCategory", result.getErrorCategory());
                row.put("durationMs", result.getDurationMs());
                row.put("thread", threads.get(result.getTransactionId()));
                outcomes.add(row);
            }

            BigDecimal finalBalance = jdbcTemplate.queryForObject(
                    "SELECT balance FROM accounts WHERE account_number = ?",
                    BigDecimal.class, accountNumber);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("accountNumber", accountNumber);
            response.put("initialBalance", DEMO_BALANCE);
            response.put("results", outcomes);
            response.put("finalBalance", finalBalance);
            response.put("exactlyOneSucceeded", successes == 1);
            log.info("event=UI_CONCURRENCY_DEMO successes={} finalBalance={}",
                    successes, finalBalance);
            return response;
        });
    }

    // ---------------------------------------------------------------

    private String createDemoAccount() {
        jdbcTemplate.update("""
                INSERT INTO customers (full_name, email)
                VALUES ('Concurrency Demo Customer', ?)
                ON CONFLICT (email) DO NOTHING
                """, DEMO_EMAIL);
        Long customerId = jdbcTemplate.queryForObject(
                "SELECT customer_id FROM customers WHERE email = ?",
                Long.class, DEMO_EMAIL);
        // Strictly increasing, so two demos in the same millisecond
        // still get different account numbers.
        long millis = lastDemoMillis.updateAndGet(
                previous -> Math.max(System.currentTimeMillis(), previous + 1));
        String accountNumber = "DEMO" + LocalDateTime.ofInstant(
                Instant.ofEpochMilli(millis), ZoneId.systemDefault())
                .format(DEMO_SUFFIX);
        jdbcTemplate.update("""
                INSERT INTO accounts (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, 'ACTIVE')
                """, accountNumber, customerId, DEMO_BALANCE);
        return accountNumber;
    }

    private static TransactionRequest withdrawal(String account, String suffix,
                                                 BigDecimal amount,
                                                 String channel) {
        return new TransactionRequest("UI-" + account + "-" + suffix,
                "WITHDRAWAL", account, null, amount.toPlainString(), channel);
    }

    /** Worker thread that processed each request, from the audit trail. */
    private Map<String, String> workerThreads(List<TransactionRequest> requests) {
        Map<String, String> threads = new HashMap<>();
        jdbcTemplate.query("""
                SELECT DISTINCT ON (t.transaction_id)
                       t.transaction_id, a.thread_name
                FROM transaction_audit a
                JOIN transactions t ON t.id = a.transaction_id
                WHERE t.transaction_id IN (?, ?)
                ORDER BY t.transaction_id, a.audit_id DESC
                """,
                rs -> {
                    threads.put(rs.getString(1), rs.getString(2));
                },
                requests.get(0).getTransactionId(),
                requests.get(1).getTransactionId());
        return threads;
    }

    private static void awaitGate(CountDownLatch gate) {
        try {
            if (!gate.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start gate was not opened");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    static Map<String, Object> toMap(BenchmarkResult result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("workers", result.workers());
        map.put("requests", result.requests());
        map.put("elapsedMs", result.elapsedNanos() / 1_000_000);
        map.put("tps", Math.round(result.transactionsPerSecond() * 10) / 10.0);
        map.put("success", result.responseSuccess());
        map.put("failed", result.responseFailed());
        map.put("rejected", result.responseRejected());
        map.put("duplicates", result.responseDuplicates());
        map.put("errors", result.executionErrors());
        map.put("processingRows", result.dbProcessing());
        map.put("negativeBalances", result.negativeBalances());
        map.put("initialTotal", result.initialTotal());
        map.put("finalTotal", result.finalTotal());
        map.put("expectedFinalTotal", result.expectedFinalTotal());
        map.put("moneyConserved",
                result.finalTotal().compareTo(result.expectedFinalTotal()) == 0);
        map.put("correct", result.correct());
        return map;
    }

    @FunctionalInterface
    private interface Work<T> {
        T run() throws Exception;
    }

    private <T> T locked(Work<T> work) {
        if (!permit.tryAcquire()) {
            throw new OperationBusyException();
        }
        try {
            return work.run();
        } catch (RuntimeException exception) {
            throw exception;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        } catch (ExecutionException exception) {
            throw new IllegalStateException(exception.getCause());
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        } finally {
            permit.release();
        }
    }
}
