package com.banking.transaction.simulator;

/**
 * What a simulated request was generated to exercise. The actual
 * outcome can differ at run time. For example, a WITHDRAWAL can fail
 * for insufficient balance or an inactive account.
 */
public enum RequestKind {
    DEPOSIT,
    WITHDRAWAL,
    TRANSFER,
    /** Uses a non-existent account; expected FAILED / ACCOUNT_NOT_FOUND. */
    UNKNOWN_ACCOUNT,
    /** Fails input validation; expected REJECTED. */
    INVALID,
    /** Exact repeat of an earlier request; exercises idempotency. */
    DUPLICATE
}
