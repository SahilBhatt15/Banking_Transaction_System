package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

public class BankingException extends RuntimeException {

    private final ErrorCategory errorCategory;

    public BankingException(ErrorCategory errorCategory,
                            String message) {

        super(message);
        this.errorCategory = errorCategory;
    }

    public BankingException(ErrorCategory errorCategory,
                            String message,
                            Throwable cause) {

        super(message, cause);
        this.errorCategory = errorCategory;
    }

    public ErrorCategory getErrorCategory() {
        return errorCategory;
    }
}