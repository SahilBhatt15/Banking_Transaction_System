package com.banking.transaction.service;

import com.banking.transaction.exception.InvalidTransactionException;
import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionChannel;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionType;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.util.MonetaryConstants;
import com.banking.transaction.util.TransactionConstants;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

@Component
public class TransactionRequestValidator {

    public ValidatedTransaction validate(TransactionRequest request) {

        if (request == null) {
            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_TRANSACTION_ID,
                    "Transaction request must not be null"
            );
        }

        String transactionId =
                validateTransactionId(request.getTransactionId());

        TransactionType transactionType =
                validateTransactionType(request.getTransactionType());

        BigDecimal amount =
                validateAmount(request.getAmount());

        TransactionChannel channel =
                validateChannel(request.getChannel());

        String sourceAccount =
                normalize(request.getSourceAccountNumber());

        String destinationAccount =
                normalize(request.getDestinationAccountNumber());

        validateAccounts(
                transactionType,
                sourceAccount,
                destinationAccount
        );

        validateUpi(transactionType, channel, amount);

        return new ValidatedTransaction(
                transactionId,
                transactionType,
                sourceAccount,
                destinationAccount,
                amount,
                channel
        );
    }

    private String validateTransactionId(String value) {

        String transactionId = normalize(value);

        if (transactionId == null
                || transactionId.indexOf('\0') >= 0
                || transactionId.length()
                > TransactionConstants.MAX_TRANSACTION_ID_LENGTH) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_TRANSACTION_ID,
                    "Transaction ID is missing or exceeds the allowed length"
            );
        }

        return transactionId;
    }

    private TransactionType validateTransactionType(String value) {

        String type = normalize(value);

        if (type == null) {
            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_TRANSACTION_TYPE,
                    "Transaction type is required"
            );
        }

        try {
            return TransactionType.valueOf(
                    type.toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_TRANSACTION_TYPE,
                    "Unsupported transaction type"
            );
        }
    }

    private BigDecimal validateAmount(String value) {

        String rawAmount = normalize(value);

        if (rawAmount == null
                || !rawAmount.matches("[+-]?[0-9]+(\\.[0-9]+)?")) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_AMOUNT,
                    "Amount must be a valid decimal number"
            );
        }

        BigDecimal amount;

        try {
            amount = new BigDecimal(rawAmount);

        } catch (NumberFormatException exception) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_AMOUNT,
                    "Invalid transaction amount"
            );
        }

        if (amount.compareTo(MonetaryConstants.ZERO) <= 0) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_AMOUNT,
                    "Transaction amount must be positive"
            );
        }

        if (amount.scale() > MonetaryConstants.MONEY_SCALE) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_AMOUNT,
                    "Amount must not exceed two decimal places"
            );
        }

        if (amount.compareTo(
                MonetaryConstants.MAX_TRANSACTION_AMOUNT) > 0) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_AMOUNT,
                    "Transaction amount exceeds the supported limit"
            );
        }

        return amount.setScale(
                MonetaryConstants.MONEY_SCALE,
                RoundingMode.UNNECESSARY
        );
    }

    private TransactionChannel validateChannel(String value) {

        String channel = normalize(value);

        if (channel == null) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_CHANNEL,
                    "Transaction channel is required"
            );
        }

        try {
            return TransactionChannel.valueOf(
                    channel.toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_CHANNEL,
                    "Unsupported transaction channel"
            );
        }
    }

    /**
     * UPI rules (ADR-027): a UPI payment moves money between two
     * accounts, so only transfers may use the UPI channel, and one
     * payment may not exceed the per-transaction UPI limit.
     */
    private void validateUpi(TransactionType type,
                             TransactionChannel channel,
                             BigDecimal amount) {

        if (channel != TransactionChannel.UPI) {
            return;
        }
        if (type != TransactionType.TRANSFER) {
            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_CHANNEL,
                    "UPI is supported for transfers only"
            );
        }
        if (amount.compareTo(MonetaryConstants.UPI_TRANSACTION_LIMIT) > 0) {
            throw new InvalidTransactionException(
                    ErrorCategory.UPI_LIMIT_EXCEEDED,
                    "UPI payment exceeds the per-transaction limit of "
                            + MonetaryConstants.UPI_TRANSACTION_LIMIT
            );
        }
    }

    private void validateAccounts(
            TransactionType type,
            String sourceAccount,
            String destinationAccount) {

        switch (type) {

            case DEPOSIT -> {

                validateAccountNumber(
                        destinationAccount,
                        "Destination"
                );

                if (sourceAccount != null) {
                    throw new InvalidTransactionException(
                            ErrorCategory.INVALID_ACCOUNT,
                            "Deposit must not contain a source account"
                    );
                }
            }

            case WITHDRAWAL -> {

                validateAccountNumber(
                        sourceAccount,
                        "Source"
                );

                if (destinationAccount != null) {
                    throw new InvalidTransactionException(
                            ErrorCategory.INVALID_ACCOUNT,
                            "Withdrawal must not contain a destination account"
                    );
                }
            }

            case TRANSFER -> {

                validateAccountNumber(
                        sourceAccount,
                        "Source"
                );

                validateAccountNumber(
                        destinationAccount,
                        "Destination"
                );

                if (sourceAccount.equals(destinationAccount)) {

                    throw new InvalidTransactionException(
                            ErrorCategory.SAME_ACCOUNT_TRANSFER,
                            "Source and destination accounts must be different"
                    );
                }
            }
        }
    }

    private void validateAccountNumber(
            String accountNumber,
            String accountRole) {

        if (accountNumber == null
                || accountNumber.indexOf('\0') >= 0
                || accountNumber.length()
                > TransactionConstants.MAX_ACCOUNT_NUMBER_LENGTH) {

            throw new InvalidTransactionException(
                    ErrorCategory.INVALID_ACCOUNT,
                    accountRole + " account number is missing or invalid"
            );
        }
    }

    private String normalize(String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.strip();

        return normalized.isEmpty() ? null : normalized;
    }
}