package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

public class InvalidTransactionException extends BankingException {

    public InvalidTransactionException(ErrorCategory errorCategory,
                                       String message) {

        super(errorCategory, message);
    }
}