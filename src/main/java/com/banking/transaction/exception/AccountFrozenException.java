package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

/**
 * A debit was attempted on a FROZEN account. Credits to a frozen
 * account are still accepted (ADR-027).
 */
public class AccountFrozenException extends BankingException {

    public AccountFrozenException(String accountNumber) {
        super(
                ErrorCategory.ACCOUNT_FROZEN,
                "Account is frozen; debits are not allowed: " + accountNumber
        );
    }
}
