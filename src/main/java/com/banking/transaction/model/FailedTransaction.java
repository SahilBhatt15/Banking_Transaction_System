package com.banking.transaction.model;

import java.time.OffsetDateTime;

public class FailedTransaction {

    private final long failureId;
    private final long transactionId;
    private final ErrorCategory errorCategory;
    private final String failureReason;
    private final OffsetDateTime createdAt;

    public FailedTransaction(long failureId,
                             long transactionId,
                             ErrorCategory errorCategory,
                             String failureReason,
                             OffsetDateTime createdAt) {

        this.failureId = failureId;
        this.transactionId = transactionId;
        this.errorCategory = errorCategory;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
    }

    public long getFailureId() {
        return failureId;
    }

    public long getTransactionId() {
        return transactionId;
    }

    public ErrorCategory getErrorCategory() {
        return errorCategory;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}