package com.banking.transaction.service;

import com.banking.transaction.concurrency.TransactionExecutor;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end check: requests submitted through the bounded executor are
 * processed by the real service against PostgreSQL.
 * Fixtures and cleanup: {@link ProcessingIntegrationTestSupport}.
 */
class ExecutorProcessingIntegrationTest
        extends ProcessingIntegrationTestSupport {

    private static final int REQUESTS = 400;

    @Test
    void shouldProcessMixedWorkloadThroughBoundedExecutor()
            throws Exception {

        String a = createAccount("A", "1000.00", "ACTIVE");
        String b = createAccount("B", "1000.00", "ACTIVE");

        List<Future<TransactionResult>> futures = new ArrayList<>();

        try (TransactionExecutor executor = new TransactionExecutor(
                processingService::processRequest, 5, 10)) {

            for (int i = 0; i < REQUESTS; i++) {
                // Alternate the transfer direction to exercise lock order.
                TransactionRequest request = i % 2 == 0
                        ? new TransactionRequest(txId("E" + i), "TRANSFER",
                                a, b, "1.00", "INTERNET_BANKING")
                        : new TransactionRequest(txId("E" + i), "TRANSFER",
                                b, a, "1.00", "INTERNET_BANKING");
                futures.add(executor.submit(request));
            }

            assertTrue(executor.shutdownAndAwait(60, TimeUnit.SECONDS));
        }

        for (Future<TransactionResult> future : futures) {
            assertEquals(TransactionStatus.SUCCESS,
                    future.get().getStatus());
        }

        // Equal transfers in each direction: balances return to start.
        assertBalance(a, "1000.00");
        assertBalance(b, "1000.00");

        List<String> threadNames = jdbcTemplate.queryForList(
                """
                SELECT DISTINCT a.thread_name
                FROM transaction_audit a
                JOIN transactions t ON t.id = a.transaction_id
                WHERE t.transaction_id LIKE ?
                """,
                String.class, txPrefix() + "%");

        assertFalse(threadNames.isEmpty());
        assertTrue(threadNames.size() <= 5);
        assertTrue(threadNames.stream().allMatch(n ->
                n.startsWith(TransactionExecutor.WORKER_NAME_PREFIX)));
    }
}
