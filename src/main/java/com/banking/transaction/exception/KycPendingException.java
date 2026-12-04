package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;

/**
 * A debit was attempted on an account whose customer has KYC PENDING.
 * Credits are still accepted (ADR-027).
 */
public class KycPendingException extends BankingException {

    public KycPendingException(String accountNumber) {
        super(
                ErrorCategory.KYC_PENDING,
                "Customer KYC is pending; debits are not allowed: "
                        + accountNumber
        );
    }
}
