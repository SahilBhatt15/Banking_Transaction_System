package com.banking.transaction.simulator;

import java.math.BigDecimal;

/**
 * Parameters for a reproducible simulated workload (ADR-017).
 * The same configuration and seed always produce the same requests.
 *
 * @param seed               random seed
 * @param requestCount       number of requests to generate
 * @param depositWeight      relative weight of valid deposits
 * @param withdrawalWeight   relative weight of valid withdrawals
 * @param transferWeight     relative weight of valid transfers
 * @param invalidRate        share of requests that fail validation
 * @param duplicateRate      share that exactly repeat an earlier request
 * @param unknownAccountRate share of valid-looking requests that use a
 *                           non-existent account (ACCOUNT_NOT_FOUND)
 * @param minAmount          smallest generated amount (2 decimals)
 * @param maxAmount          largest generated amount (2 decimals)
 */
public record WorkloadConfig(
        long seed,
        int requestCount,
        int depositWeight,
        int withdrawalWeight,
        int transferWeight,
        double invalidRate,
        double duplicateRate,
        double unknownAccountRate,
        BigDecimal minAmount,
        BigDecimal maxAmount) {

    public WorkloadConfig {

        if (requestCount < 1) {
            throw new IllegalArgumentException("requestCount must be >= 1");
        }
        if (depositWeight < 0 || withdrawalWeight < 0 || transferWeight < 0
                || depositWeight + withdrawalWeight + transferWeight == 0) {
            throw new IllegalArgumentException(
                    "Weights must be non-negative and not all zero");
        }
        requireRate(invalidRate, "invalidRate");
        requireRate(duplicateRate, "duplicateRate");
        requireRate(unknownAccountRate, "unknownAccountRate");
        if (invalidRate + duplicateRate > 1.0) {
            throw new IllegalArgumentException(
                    "invalidRate + duplicateRate must not exceed 1");
        }
        if (minAmount == null || maxAmount == null
                || minAmount.scale() > 2 || maxAmount.scale() > 2
                || minAmount.signum() <= 0
                || minAmount.compareTo(maxAmount) > 0) {
            throw new IllegalArgumentException(
                    "Amounts must satisfy 0 < minAmount <= maxAmount "
                            + "with at most 2 decimals");
        }
    }

    /**
     * Default benchmark mix: 30% deposits, 30% withdrawals and 40%
     * transfers. Also 2% invalid, 2% duplicate and 1% unknown account.
     * Amounts range from 1.00 to 5000.00.
     */
    public static WorkloadConfig defaults(long seed, int requestCount) {
        return new WorkloadConfig(seed, requestCount, 30, 30, 40,
                0.02, 0.02, 0.01,
                new BigDecimal("1.00"), new BigDecimal("5000.00"));
    }

    private static void requireRate(double rate, String name) {
        if (!(rate >= 0.0 && rate <= 1.0)) {
            throw new IllegalArgumentException(name + " must be in [0, 1]");
        }
    }
}
