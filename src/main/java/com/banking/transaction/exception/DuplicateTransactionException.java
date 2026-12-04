package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

public class DuplicateTransactionException extends BankingException {

    public DuplicateTransactionException(String transactionId) {

        super(
                ErrorCategory.DUPLICATE_TRANSACTION,
                "Conflicting duplicate transaction ID: " + transactionId
        );
    }
}