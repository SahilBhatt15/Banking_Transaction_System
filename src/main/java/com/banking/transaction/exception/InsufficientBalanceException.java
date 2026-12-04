package com.banking.transaction.exception;

import com.banking.transaction.model.ErrorCategory;
import java.math.BigDecimal;

public class InsufficientBalanceException extends BankingException {

    public InsufficientBalanceException(String accountNumber,
                                        BigDecimal availableBalance,
                                        BigDecimal requestedAmount) {

        super(
                ErrorCategory.INSUFFICIENT_BALANCE,
                "Insufficient balance in account: " + accountNumber
                        + ". Available balance: " + availableBalance
                        + ", Requested amount: " + requestedAmount
        );
    }
}