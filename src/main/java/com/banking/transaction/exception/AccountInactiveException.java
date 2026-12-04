package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

public class AccountInactiveException extends BankingException {

    public AccountInactiveException(String accountNumber) {

        super(
                ErrorCategory.ACCOUNT_INACTIVE,
                "Account is inactive: " + accountNumber
        );
    }
}