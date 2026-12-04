package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;
import java.math.BigDecimal;

public class BalanceLimitExceededException extends BankingException {

    public BalanceLimitExceededException(String accountNumber,
                                         BigDecimal attemptedBalance) {

        super(
                ErrorCategory.BALANCE_LIMIT_EXCEEDED,
                "Maximum supported balance exceeded for account: "
                        + accountNumber
                        + ". Attempted balance: " + attemptedBalance
        );
    }
}