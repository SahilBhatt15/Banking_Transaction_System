package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

public class AccountNotFoundException extends BankingException {

    public AccountNotFoundException(String accountNumber) {

        super(
                ErrorCategory.ACCOUNT_NOT_FOUND,
                "Account not found: " + accountNumber
        );
    }
}