package com.banking.transaction.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Transaction {

    private final long id;
    private final String transactionId;
    private final String transactionType;
    private final Long sourceAccountId;
    private final Long destinationAccountId;
    private final String requestedSourceAccount;
    private final String requestedDestinationAccount;
    private final String requestedAmount;
    private final BigDecimal amount;
    private final String channel;
    private final TransactionStatus status;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime processedAt;

    public Transaction(long id,
                       String transactionId,
                       String transactionType,
                       Long sourceAccountId,
                       Long destinationAccountId,
                       String requestedSourceAccount,
                       String requestedDestinationAccount,
                       String requestedAmount,
                       BigDecimal amount,
                       String channel,
                       TransactionStatus status,
                       OffsetDateTime createdAt,
                       OffsetDateTime processedAt) {

        this.id = id;
        this.transactionId = transactionId;
        this.transactionType = transactionType;
        this.sourceAccountId = sourceAccountId;
        this.destinationAccountId = destinationAccountId;
        this.requestedSourceAccount = requestedSourceAccount;
        this.requestedDestinationAccount = requestedDestinationAccount;
        this.requestedAmount = requestedAmount;
        this.amount = amount;
        this.channel = channel;
        this.status = status;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    public long getId() {
        return id;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public Long getSourceAccountId() {
        return sourceAccountId;
    }

    public Long getDestinationAccountId() {
        return destinationAccountId;
    }

    public String getRequestedSourceAccount() {
        return requestedSourceAccount;
    }

    public String getRequestedDestinationAccount() {
        return requestedDestinationAccount;
    }

    public String getRequestedAmount() {
        return requestedAmount;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getChannel() {
        return channel;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getProcessedAt() {
        return processedAt;
    }

    public boolean isSuccessful() {
        return status == TransactionStatus.SUCCESS;
    }
}