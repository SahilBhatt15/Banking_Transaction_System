package com.banking.transaction.service;

import com.banking.transaction.exception.InvalidTransactionException;
import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionChannel;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionType;
import com.banking.transaction.model.ValidatedTransaction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class TransactionRequestValidatorTest {

    private final TransactionRequestValidator validator =
            new TransactionRequestValidator();

    @Test
    void shouldAcceptValidDeposit() {

        TransactionRequest request = new TransactionRequest(
                "TXN1001", "DEPOSIT", null,
                "ACC1001", "5000.00", "ATM"
        );

        ValidatedTransaction result = validator.validate(request);

        assertEquals("TXN1001", result.getTransactionId());
        assertEquals(TransactionType.DEPOSIT,
                result.getTransactionType());
        assertNull(result.getSourceAccountNumber());
        assertEquals("ACC1001",
                result.getDestinationAccountNumber());
        assertEquals(new BigDecimal("5000.00"),
                result.getAmount());
        assertEquals(TransactionChannel.ATM,
                result.getChannel());
    }

    @Test
    void shouldAcceptValidWithdrawal() {

        TransactionRequest request = new TransactionRequest(
                "TXN1002", "WITHDRAWAL", "ACC1001",
                null, "2000.00", "BRANCH"
        );

        ValidatedTransaction result = validator.validate(request);

        assertEquals(TransactionType.WITHDRAWAL,
                result.getTransactionType());
        assertEquals("ACC1001",
                result.getSourceAccountNumber());
        assertNull(result.getDestinationAccountNumber());
        assertEquals(new BigDecimal("2000.00"),
                result.getAmount());
    }

    @Test
    void shouldAcceptValidTransfer() {

        TransactionRequest request = new TransactionRequest(
                "TXN1003", "TRANSFER", "ACC1001",
                "ACC1002", "3000.00", "MOBILE_BANKING"
        );

        ValidatedTransaction result = validator.validate(request);

        assertEquals(TransactionType.TRANSFER,
                result.getTransactionType());
        assertEquals("ACC1001",
                result.getSourceAccountNumber());
        assertEquals("ACC1002",
                result.getDestinationAccountNumber());
        assertEquals(new BigDecimal("3000.00"),
                result.getAmount());
    }

    @Test
    void shouldRejectNullRequest() {

        assertInvalid(
                null,
                ErrorCategory.INVALID_TRANSACTION_ID
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectMissingTransactionId(String transactionId) {

        TransactionRequest request = new TransactionRequest(
                transactionId, "DEPOSIT", null,
                "ACC1001", "5000", "ATM"
        );

        assertInvalid(
                request,
                ErrorCategory.INVALID_TRANSACTION_ID
        );
    }

    @Test
    void shouldRejectOversizedTransactionId() {

        TransactionRequest request = new TransactionRequest(
                "T".repeat(101), "DEPOSIT", null,
                "ACC1001", "5000", "ATM"
        );

        assertInvalid(
                request,
                ErrorCategory.INVALID_TRANSACTION_ID
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "PAYMENT", "INVALID"})
    void shouldRejectInvalidTransactionType(String type) {

        TransactionRequest request = new TransactionRequest(
                "TXN1004", type, null,
                "ACC1001", "5000", "ATM"
        );

        assertInvalid(
                request,
                ErrorCategory.INVALID_TRANSACTION_TYPE
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "0",
            "0.00",
            "-500",
            "-0.01",
            "100.123",
            "0.001",
            "abc",
            "NaN",
            "Infinity",
            "1E5",
            "1,000",
            "100000000000000000.00"
    })
    void shouldRejectInvalidAmounts(String amount) {

        TransactionRequest request = new TransactionRequest(
                "TXN1005", "DEPOSIT", null,
                "ACC1001", amount, "ATM"
        );

        assertInvalid(
                request,
                ErrorCategory.INVALID_AMOUNT
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "0.01",
            "5000",
            "5000.5",
            "5000.50",
            "99999999999999999.99"
    })
    void shouldAcceptValidAmounts(String amount) {

        TransactionRequest request = new TransactionRequest(
                "TXN1006", "DEPOSIT", null,
                "ACC1001", amount, "ATM"
        );

        ValidatedTransaction result = validator.validate(request);

        assertEquals(
                new BigDecimal(amount).setScale(2),
                result.getAmount()
        );

        assertEquals(2, result.getAmount().scale());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "UPI", "INVALID"})
    void shouldRejectInvalidChannel(String channel) {

        TransactionRequest request = new TransactionRequest(
                "TXN1007", "DEPOSIT", null,
                "ACC1001", "5000", channel
        );

        assertInvalid(
                request,
                ErrorCategory.INVALID_CHANNEL
        );
    }

    @Test
    void shouldRejectDepositWithoutDestinationAccount() {

        TransactionRequest request = new TransactionRequest(
                "TXN1008", "DEPOSIT", null,
                null, "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectDepositWithSourceAccount() {

        TransactionRequest request = new TransactionRequest(
                "TXN1009", "DEPOSIT", "ACC1001",
                "ACC1002", "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectWithdrawalWithoutSourceAccount() {

        TransactionRequest request = new TransactionRequest(
                "TXN1010", "WITHDRAWAL", null,
                null, "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectWithdrawalWithDestinationAccount() {

        TransactionRequest request = new TransactionRequest(
                "TXN1011", "WITHDRAWAL", "ACC1001",
                "ACC1002", "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectTransferWithoutSourceAccount() {

        TransactionRequest request = new TransactionRequest(
                "TXN1012", "TRANSFER", null,
                "ACC1002", "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectTransferWithoutDestinationAccount() {

        TransactionRequest request = new TransactionRequest(
                "TXN1013", "TRANSFER", "ACC1001",
                null, "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectSameAccountTransfer() {

        TransactionRequest request = new TransactionRequest(
                "TXN1014", "TRANSFER", "ACC1001",
                "ACC1001", "5000", "ATM"
        );

        assertInvalid(
                request,
                ErrorCategory.SAME_ACCOUNT_TRANSFER
        );
    }

    @Test
    void shouldRejectOversizedAccountNumber() {

        TransactionRequest request = new TransactionRequest(
                "TXN1015", "DEPOSIT", null,
                "A".repeat(31), "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectTransactionIdContainingNulCharacter() {

        TransactionRequest request = new TransactionRequest(
                "TXN" + (char) 0 + "1017", "DEPOSIT", null,
                "ACC1001", "5000", "ATM"
        );

        assertInvalid(
                request,
                ErrorCategory.INVALID_TRANSACTION_ID
        );
    }

    @Test
    void shouldRejectSourceAccountContainingNulCharacter() {

        TransactionRequest request = new TransactionRequest(
                "TXN1018", "WITHDRAWAL", "ACC" + (char) 0 + "1001",
                null, "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldRejectDestinationAccountContainingNulCharacter() {

        TransactionRequest request = new TransactionRequest(
                "TXN1019", "DEPOSIT", null,
                "ACC" + (char) 0 + "1001", "5000", "ATM"
        );

        assertInvalid(request, ErrorCategory.INVALID_ACCOUNT);
    }

    @Test
    void shouldNormalizeWhitespaceAndEnumCase() {

        TransactionRequest request = new TransactionRequest(
                " TXN1016 ", " deposit ", null,
                " ACC1001 ", " 5000.5 ", " atm "
        );

        ValidatedTransaction result = validator.validate(request);

        assertEquals("TXN1016", result.getTransactionId());
        assertEquals(TransactionType.DEPOSIT,
                result.getTransactionType());
        assertEquals("ACC1001",
                result.getDestinationAccountNumber());
        assertEquals(new BigDecimal("5000.50"),
                result.getAmount());
        assertEquals(TransactionChannel.ATM,
                result.getChannel());
    }

    @Test
    void shouldAcceptUpiTransferUpToTheLimit() {

        ValidatedTransaction result = validator.validate(new TransactionRequest(
                "UPI1", "TRANSFER", "ACC1", "ACC2", "100000.00", "upi"));

        assertEquals(TransactionChannel.UPI, result.getChannel());
        assertEquals(new BigDecimal("100000.00"), result.getAmount());
    }

    @Test
    void shouldRejectUpiAboveTheLimit() {

        assertInvalid(new TransactionRequest(
                "UPI2", "TRANSFER", "ACC1", "ACC2", "100000.01", "UPI"),
                ErrorCategory.UPI_LIMIT_EXCEEDED);
    }

    @Test
    void shouldRejectUpiForDepositAndWithdrawal() {

        assertInvalid(new TransactionRequest(
                "UPI3", "DEPOSIT", null, "ACC1", "10.00", "UPI"),
                ErrorCategory.INVALID_CHANNEL);
        assertInvalid(new TransactionRequest(
                "UPI4", "WITHDRAWAL", "ACC1", null, "10.00", "UPI"),
                ErrorCategory.INVALID_CHANNEL);
    }

    @Test
    void upiLimitShouldNotApplyToOtherChannels() {

        ValidatedTransaction result = validator.validate(new TransactionRequest(
                "UPI5", "TRANSFER", "ACC1", "ACC2", "500000.00",
                "INTERNET_BANKING"));

        assertEquals(new BigDecimal("500000.00"), result.getAmount());
    }

    private void assertInvalid(
            TransactionRequest request,
            ErrorCategory expectedCategory) {

        InvalidTransactionException exception = assertThrows(
                InvalidTransactionException.class,
                () -> validator.validate(request)
        );

        assertEquals(
                expectedCategory,
                exception.getErrorCategory()
        );
    }
}