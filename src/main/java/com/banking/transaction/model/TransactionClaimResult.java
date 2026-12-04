package com.banking.transaction.model;

import java.util.Objects;

/**
 * Immutable outcome of a transaction ID claim.
 */
public final class TransactionClaimResult {

    private final ClaimOutcome outcome;
    private final long internalId;
    private final TransactionStatus existingStatus;

    private TransactionClaimResult(ClaimOutcome outcome,
                                   long internalId,
                                   TransactionStatus existingStatus) {

        this.outcome = Objects.requireNonNull(outcome);
        this.internalId = internalId;
        this.existingStatus = existingStatus;
    }

    public static TransactionClaimResult claimed(long internalId) {
        return new TransactionClaimResult(
                ClaimOutcome.CLAIMED, internalId, null);
    }

    public static TransactionClaimResult duplicate(ClaimOutcome outcome,
                                                   Transaction existing) {

        if (outcome == ClaimOutcome.CLAIMED) {
            throw new IllegalArgumentException(
                    "A duplicate outcome is required");
        }

        return new TransactionClaimResult(
                outcome, existing.getId(), existing.getStatus());
    }

    public ClaimOutcome getOutcome() {
        return outcome;
    }

    /**
     * Internal ID of the new row when CLAIMED, otherwise the
     * internal ID of the original row.
     */
    public long getInternalId() {
        return internalId;
    }

    /**
     * Status of the original row for duplicate outcomes;
     * null when CLAIMED.
     */
    public TransactionStatus getExistingStatus() {
        return existingStatus;
    }

    public boolean isClaimed() {
        return outcome == ClaimOutcome.CLAIMED;
    }
}
