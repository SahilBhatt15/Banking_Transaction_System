package com.banking.transaction.model;

import java.math.BigDecimal;

public final class ValidatedTransaction {

    private final String transactionId;
    private final TransactionType transactionType;
    private final String sourceAccountNumber;
    private final String destinationAccountNumber;
    private final BigDecimal amount;
    private final TransactionChannel channel;

    public ValidatedTransaction(
            String transactionId,
            TransactionType transactionType,
            String sourceAccountNumber,
            String destinationAccountNumber,
            BigDecimal amount,
            TransactionChannel channel) {

        this.transactionId = transactionId;
        this.transactionType = transactionType;
        this.sourceAccountNumber = sourceAccountNumber;
        this.destinationAccountNumber = destinationAccountNumber;
        this.amount = amount;
        this.channel = channel;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public String getSourceAccountNumber() {
        return sourceAccountNumber;
    }

    public String getDestinationAccountNumber() {
        return destinationAccountNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public TransactionChannel getChannel() {
        return channel;
    }
}