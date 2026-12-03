package com.banking.transaction.model;

import java.time.OffsetDateTime;

public class Customer {

    private final long customerId;
    private final String fullName;
    private final String email;
    private final OffsetDateTime createdAt;

    public Customer(long customerId,
                    String fullName,
                    String email,
                    OffsetDateTime createdAt) {

        this.customerId = customerId;
        this.fullName = fullName;
        this.email = email;
        this.createdAt = createdAt;
    }

    public long getCustomerId() {
        return customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}