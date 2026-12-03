package com.banking.transaction.model;

public class TransactionRequest {

    private final String transactionId;
    private final String transactionType;
    private final String sourceAccountNumber;
    private final String destinationAccountNumber;
    private final String amount;
    private final String channel;

    public TransactionRequest(String transactionId,
                              String transactionType,
                              String sourceAccountNumber,
                              String destinationAccountNumber,
                              String amount,
                              String channel) {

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

    public String getTransactionType() {
        return transactionType;
    }

    public String getSourceAccountNumber() {
        return sourceAccountNumber;
    }

    public String getDestinationAccountNumber() {
        return destinationAccountNumber;
    }

    public String getAmount() {
        return amount;
    }

    public String getChannel() {
        return channel;
    }
}