package com.banking.transaction.model;

/**
 * Know-your-customer status of a customer (ADR-027).
 */
public enum KycStatus {
    VERIFIED,
    /** The customer cannot debit an account until KYC is verified. */
    PENDING
}
