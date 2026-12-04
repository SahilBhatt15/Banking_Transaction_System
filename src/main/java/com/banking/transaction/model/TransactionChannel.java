package com.banking.transaction.model;

public enum TransactionChannel {

    ATM,
    INTERNET_BANKING,
    MOBILE_BANKING,
    BRANCH,
    /** UPI payments; allowed for transfers only (ADR-027). */
    UPI
}