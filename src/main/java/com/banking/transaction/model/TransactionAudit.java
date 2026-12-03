package com.banking.transaction.model;

import java.time.OffsetDateTime;

public class TransactionAudit {

    private final long auditId;
    private final long transactionId;
    private final String eventType;
    private final String threadName;
    private final String result;
    private final long durationMs;
    private final String message;
    private final OffsetDateTime createdAt;

    public TransactionAudit(long auditId,
                            long transactionId,
                            String eventType,
                            String threadName,
                            String result,
                            long durationMs,
                            String message,
                            OffsetDateTime createdAt) {

        this.auditId = auditId;
        this.transactionId = transactionId;
        this.eventType = eventType;
        this.threadName = threadName;
        this.result = result;
        this.durationMs = durationMs;
        this.message = message;
        this.createdAt = createdAt;
    }

    public long getAuditId() {
        return auditId;
    }

    public long getTransactionId() {
        return transactionId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getThreadName() {
        return threadName;
    }

    public String getResult() {
        return result;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public String getMessage() {
        return message;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}