package com.banking.transaction.benchmark;

import java.math.BigDecimal;
import java.util.List;

/**
 * Configuration for one benchmark session. All runs in a session use
 * the same workload and starting state, and differ only in worker
 * count (ADR-017).
 */
public record BenchmarkSettings(
        long seed,
        int requests,
        List<Integer> workerCounts,
        int queueCapacity,
        int accounts,
        int inactiveAccounts,
        BigDecimal initialBalance,
        int warmupRequests,
        long runTimeoutSeconds) {

    public BenchmarkSettings {

        if (requests < 1 || queueCapacity < 1 || warmupRequests < 0
                || runTimeoutSeconds < 1) {
            throw new IllegalArgumentException("Invalid benchmark settings");
        }
        if (workerCounts == null || workerCounts.isEmpty()
                || workerCounts.stream().anyMatch(w -> w == null || w < 1)) {
            throw new IllegalArgumentException(
                    "workerCounts must contain positive values");
        }
        workerCounts = List.copyOf(workerCounts);
    }
}
