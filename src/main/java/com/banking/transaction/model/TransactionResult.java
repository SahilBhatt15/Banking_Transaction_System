package com.banking.transaction.model;

public class TransactionResult {

    private final String transactionId;
    private final TransactionStatus status;
    private final ErrorCategory errorCategory;
    private final String message;
    private final long durationMs;
    private final boolean duplicate;

    public TransactionResult(String transactionId,
                             TransactionStatus status,
                             ErrorCategory errorCategory,
                             String message,
                             long durationMs,
                             boolean duplicate) {

        this.transactionId = transactionId;
        this.status = status;
        this.errorCategory = errorCategory;
        this.message = message;
        this.durationMs = durationMs;
        this.duplicate = duplicate;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public ErrorCategory getErrorCategory() {
        return errorCategory;
    }

    public String getMessage() {
        return message;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean isDuplicate() {
        return duplicate;
    }

    public boolean isSuccessful() {
        return status == TransactionStatus.SUCCESS;
    }
}