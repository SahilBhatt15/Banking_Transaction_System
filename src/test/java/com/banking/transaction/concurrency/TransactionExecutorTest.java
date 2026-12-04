package com.banking.transaction.concurrency;

import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the bounded executor. A fake processor is used, so no
 * database is involved. Timing is controlled with latches, not sleeps,
 * except where the test checks that a call stays blocked.
 */
@Timeout(30)
class TransactionExecutorTest {

    private static TransactionRequest request(int i) {
        return new TransactionRequest("T" + i, "DEPOSIT", null,
                "ACC", "1.00", "ATM");
    }

    private static TransactionResult success(TransactionRequest r) {
        return new TransactionResult(r.getTransactionId(),
                TransactionStatus.SUCCESS, null, "ok", 0, false);
    }

    @Test
    void shouldProcessEverySubmittedRequestAndReturnItsResult()
            throws Exception {

        try (TransactionExecutor executor =
                     new TransactionExecutor(
                             TransactionExecutorTest::success, 4, 10)) {

            List<Future<TransactionResult>> futures = new ArrayList<>();
            for (int i = 0; i < 1000; i++) {
                futures.add(executor.submit(request(i)));
            }

            for (int i = 0; i < futures.size(); i++) {
                assertEquals("T" + i, futures.get(i)
                        .get(10, TimeUnit.SECONDS).getTransactionId());
            }
        }
    }

    @Test
    void shouldNeverRunMoreTasksThanWorkers() throws Exception {

        int workers = 3;
        AtomicInteger running = new AtomicInteger();
        AtomicInteger maxRunning = new AtomicInteger();

        Function<TransactionRequest, TransactionResult> processor = r -> {
            int now = running.incrementAndGet();
            maxRunning.accumulateAndGet(now, Math::max);
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            running.decrementAndGet();
            return success(r);
        };

        try (TransactionExecutor executor =
                     new TransactionExecutor(processor, workers, 5)) {
            for (int i = 0; i < 200; i++) {
                executor.submit(request(i));
            }
            assertTrue(executor.shutdownAndAwait(20, TimeUnit.SECONDS));
        }

        assertEquals(workers, maxRunning.get(),
                "All workers should be used, but never more");
    }

    /**
     * Backpressure: with 1 worker and queue capacity 1, two requests fit
     * (one running, one queued). The third submit must block until
     * capacity is freed, and must not be rejected.
     */
    @Test
    void shouldBlockSubmitterWhenPoolAndQueueAreFull() throws Exception {

        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch firstStarted = new CountDownLatch(1);

        Function<TransactionRequest, TransactionResult> processor = r -> {
            firstStarted.countDown();
            try {
                assertTrue(release.await(10, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return success(r);
        };

        try (TransactionExecutor executor =
                     new TransactionExecutor(processor, 1, 1)) {

            executor.submit(request(1));
            assertTrue(firstStarted.await(5, TimeUnit.SECONDS));
            executor.submit(request(2));

            AtomicReference<Future<TransactionResult>> third =
                    new AtomicReference<>();
            Thread submitter = new Thread(() -> {
                try {
                    third.set(executor.submit(request(3)));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            submitter.start();

            submitter.join(300);
            assertTrue(submitter.isAlive(),
                    "Third submit should be blocked by backpressure");

            release.countDown();
            submitter.join(5000);
            assertFalse(submitter.isAlive());

            assertEquals("T3", third.get()
                    .get(5, TimeUnit.SECONDS).getTransactionId());
        }
    }

    /**
     * Regression test for the permit-release window: a task releases its
     * permit just before its worker polls the next queued task. Tiny
     * tasks with the smallest pool make that window as likely as
     * possible. No submit may ever be rejected.
     */
    @Test
    void shouldNeverRejectUnderRapidSubmissionWithMinimalCapacity()
            throws Exception {

        try (TransactionExecutor executor =
                     new TransactionExecutor(
                             TransactionExecutorTest::success, 1, 1)) {

            for (int i = 0; i < 20_000; i++) {
                assertDoesNotThrow(() -> executor.submit(request(0)));
            }

            assertTrue(executor.shutdownAndAwait(20, TimeUnit.SECONDS));
            assertEquals(20_000L, executor.getCompletedTaskCount());
        }
    }

    @Test
    void shouldReleaseCapacityWhenProcessorThrows() throws Exception {

        Function<TransactionRequest, TransactionResult> failing = r -> {
            throw new IllegalStateException("boom");
        };

        try (TransactionExecutor executor =
                     new TransactionExecutor(failing, 1, 1)) {

            // Far more submits than permits: would hang if failed tasks
            // did not return their permits.
            for (int i = 0; i < 50; i++) {
                Future<TransactionResult> future =
                        executor.submit(request(i));
                ExecutionException exception = assertThrows(
                        ExecutionException.class,
                        () -> future.get(5, TimeUnit.SECONDS));
                assertInstanceOf(IllegalStateException.class,
                        exception.getCause());
            }
        }
    }

    @Test
    void shouldFinishAcceptedWorkOnShutdownAndRejectNewWork()
            throws Exception {

        AtomicInteger processed = new AtomicInteger();

        TransactionExecutor executor = new TransactionExecutor(r -> {
            processed.incrementAndGet();
            return success(r);
        }, 2, 100);

        for (int i = 0; i < 100; i++) {
            executor.submit(request(i));
        }

        assertTrue(executor.shutdownAndAwait(10, TimeUnit.SECONDS));
        assertEquals(100, processed.get());

        assertThrows(RejectedExecutionException.class,
                () -> executor.submit(request(999)));
    }

    @Test
    void shouldUseNamedWorkerThreads() throws Exception {

        Set<String> names = ConcurrentHashMap.newKeySet();

        try (TransactionExecutor executor = new TransactionExecutor(r -> {
            names.add(Thread.currentThread().getName());
            return success(r);
        }, 2, 10)) {
            for (int i = 0; i < 50; i++) {
                executor.submit(request(i));
            }
        }

        assertFalse(names.isEmpty());
        assertTrue(names.stream().allMatch(n ->
                n.startsWith(TransactionExecutor.WORKER_NAME_PREFIX)));
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        assertThrows(IllegalArgumentException.class,
                () -> new TransactionExecutor(
                        TransactionExecutorTest::success, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new TransactionExecutor(
                        TransactionExecutorTest::success, 1, 0));
        assertThrows(NullPointerException.class,
                () -> new TransactionExecutor(null, 1, 1));
    }
}
