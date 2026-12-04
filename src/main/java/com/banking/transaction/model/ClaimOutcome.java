package com.banking.transaction.model;

/**
 * Result of attempting to claim an external transaction ID.
 */
public enum ClaimOutcome {

    /** The ID was new and is now owned by the caller. */
    CLAIMED,

    /** Identical request; the original has a final status. Replay it. */
    DUPLICATE_COMPLETED,

    /** Identical request; the original is still PROCESSING. */
    DUPLICATE_IN_PROGRESS,

    /** Same ID with different request details. REJECTED (ADR-018). */
    DUPLICATE_CONFLICT
}
