package com.banking.transaction.model;

public enum AccountStatus {

    ACTIVE,
    INACTIVE,
    /** Debit freeze: debits are refused, credits accepted (ADR-027). */
    FROZEN
}