package com.banking.transaction.benchmark;

import java.math.BigDecimal;

/**
 * Measured outcome of one benchmark run.
 *
 * <p>Response counts come from the returned TransactionResult objects.
 * Duplicates are counted separately and are also included in their
 * status count. Database counts come from the transactions table after
 * the run.
 */
public record BenchmarkResult(
        int workers,
        int requests,
        long elapsedNanos,
        long responseSuccess,
        long responseFailed,
        long responseRejected,
        long responseDuplicates,
        long executionErrors,
        long dbSuccess,
        long dbFailed,
        long dbRejected,
        long dbProcessing,
        BigDecimal initialTotal,
        BigDecimal finalTotal,
        BigDecimal expectedFinalTotal,
        long negativeBalances) {

    public double elapsedSeconds() {
        return elapsedNanos / 1_000_000_000.0;
    }

    public double transactionsPerSecond() {
        return requests / elapsedSeconds();
    }

    /** All correctness checks for the run. */
    public boolean correct() {
        return executionErrors == 0
                && dbProcessing == 0
                && negativeBalances == 0
                && finalTotal.compareTo(expectedFinalTotal) == 0
                && responseSuccess + responseFailed + responseRejected
                        == requests;
    }
}
