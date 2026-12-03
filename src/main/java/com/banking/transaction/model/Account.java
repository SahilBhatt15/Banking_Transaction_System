package com.banking.transaction.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Account {

    private final long accountId;
    private final String accountNumber;
    private final long customerId;
    private final BigDecimal balance;
    private final AccountStatus status;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public Account(long accountId,
                   String accountNumber,
                   long customerId,
                   BigDecimal balance,
                   AccountStatus status,
                   OffsetDateTime createdAt,
                   OffsetDateTime updatedAt) {

        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.customerId = customerId;
        this.balance = balance;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getAccountId() {
        return accountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public long getCustomerId() {
        return customerId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }
}