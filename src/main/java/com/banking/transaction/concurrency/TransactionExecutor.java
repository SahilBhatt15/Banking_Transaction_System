package com.banking.transaction.concurrency;

import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Bounded worker pool for transaction processing (ADR-011).
 *
 * <ul>
 *   <li>A fixed number of worker threads (core = max), so threads are
 *       reused and never created per request.</li>
 *   <li>A bounded ArrayBlockingQueue, so memory use is limited.</li>
 *   <li>Blocking backpressure: a Semaphore with
 *       (workers + queueCapacity) permits is acquired before each
 *       submit and released when the task finishes. When the pool and
 *       queue are full, submit() waits instead of dropping the request.
 *       The queue therefore never overflows, and an accepted request
 *       is never silently discarded.</li>
 * </ul>
 *
 * <p>Each task is a Callable whose result is returned as a Future.
 */
public final class TransactionExecutor implements AutoCloseable {

    private static final Logger log =
            LoggerFactory.getLogger(TransactionExecutor.class);

    public static final String WORKER_NAME_PREFIX = "txn-worker-";

    private final Function<TransactionRequest, TransactionResult> processor;
    private final ThreadPoolExecutor pool;
    private final Semaphore capacity;
    private final int workers;
    private final int queueCapacity;

    /**
     * @param processor     processes one request; normally
     *                      TransactionProcessingService::processRequest
     * @param workers       number of worker threads, at least 1
     * @param queueCapacity maximum queued tasks, at least 1
     */
    public TransactionExecutor(
            Function<TransactionRequest, TransactionResult> processor,
            int workers,
            int queueCapacity) {

        if (workers < 1) {
            throw new IllegalArgumentException("workers must be >= 1");
        }
        if (queueCapacity < 1) {
            throw new IllegalArgumentException(
                    "queueCapacity must be >= 1");
        }

        this.processor = Objects.requireNonNull(processor, "processor");
        this.workers = workers;
        this.queueCapacity = queueCapacity;
        this.capacity = new Semaphore(workers + queueCapacity);

        // The semaphore bounds the number of outstanding tasks to
        // (workers + queueCapacity). A task releases its permit just
        // before its worker polls the next queued task. In that window,
        // a new submit may already hold a permit while queueCapacity
        // tasks are still queued. The physical queue therefore has
        // `workers` slots of slack, so offer() can never fail.
        // AbortPolicy is only a safety net and is not expected to fire.
        this.pool = new ThreadPoolExecutor(
                workers,
                workers,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueCapacity + workers),
                namedThreadFactory(),
                new ThreadPoolExecutor.AbortPolicy());
    }

    /**
     * Submits a request. If all workers are busy and the queue is full,
     * this method blocks until capacity is available.
     *
     * @throws InterruptedException       if interrupted while waiting
     * @throws RejectedExecutionException if the executor is shut down
     */
    public Future<TransactionResult> submit(TransactionRequest request)
            throws InterruptedException {

        if (pool.isShutdown()) {
            throw new RejectedExecutionException("Executor is shut down");
        }

        capacity.acquire();

        try {
            return pool.submit(() -> {
                try {
                    return processor.apply(request);
                } finally {
                    capacity.release();
                }
            });

        } catch (RejectedExecutionException exception) {
            // The task was never accepted, so return its permit.
            capacity.release();
            throw exception;
        }
    }

    /**
     * Stops accepting new requests and waits for accepted requests to
     * finish.
     *
     * @return true if every accepted request finished within the timeout
     */
    public boolean shutdownAndAwait(long timeout, TimeUnit unit)
            throws InterruptedException {

        pool.shutdown();
        boolean finished = pool.awaitTermination(timeout, unit);

        if (!finished) {
            log.warn("event=EXECUTOR_SHUTDOWN_TIMEOUT workers={} "
                            + "activeTasks={} queuedTasks={}",
                    workers, pool.getActiveCount(), pool.getQueue().size());
        }

        return finished;
    }

    /**
     * Graceful close: waits up to 5 minutes for accepted requests.
     * Never cancels in-flight work, because a cancelled transaction
     * could leave an uncertain outcome.
     */
    @Override
    public void close() throws InterruptedException {
        shutdownAndAwait(5, TimeUnit.MINUTES);
    }

    public int getWorkers() {
        return workers;
    }

    public int getQueueCapacity() {
        return queueCapacity;
    }

    public long getCompletedTaskCount() {
        return pool.getCompletedTaskCount();
    }

    private static ThreadFactory namedThreadFactory() {

        AtomicInteger counter = new AtomicInteger(1);

        return runnable -> {
            Thread thread = new Thread(runnable,
                    WORKER_NAME_PREFIX + counter.getAndIncrement());
            thread.setDaemon(false);
            return thread;
        };
    }
}
