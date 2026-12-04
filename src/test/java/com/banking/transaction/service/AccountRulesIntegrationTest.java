package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Frozen accounts, pending KYC and UPI payments (ADR-027), processed
 * end to end against banking_test_db.
 *
 * <p>Rules: a FROZEN account or a customer with KYC PENDING cannot be
 * debited but can be credited. UPI is allowed for transfers only, up
 * to 1,00,000.00 per payment.
 */
class AccountRulesIntegrationTest extends ProcessingIntegrationTestSupport {

    // ------------------------------------------------------ frozen

    @Test
    void frozenAccountShouldRefuseWithdrawal() {

        String frozen = createAccount("F", "5000.00", "FROZEN");

        TransactionResult result =
                processingService.process(withdrawal("W", frozen, "100.00"));

        assertFailed(result, "W", ErrorCategory.ACCOUNT_FROZEN);
        assertBalance(frozen, "5000.00");
    }

    @Test
    void frozenAccountShouldRefuseOutgoingTransferAndKeepBothBalances() {

        String frozen = createAccount("F", "5000.00", "FROZEN");
        String other = createAccount("O", "100.00", "ACTIVE");

        TransactionResult result = processingService.process(
                transfer("T", frozen, other, "300.00"));

        assertFailed(result, "T", ErrorCategory.ACCOUNT_FROZEN);
        assertBalance(frozen, "5000.00");
        assertBalance(other, "100.00");
    }

    @Test
    void frozenAccountShouldAcceptCredits() {

        String frozen = createAccount("F", "5000.00", "FROZEN");
        String other = createAccount("O", "1000.00", "ACTIVE");

        assertEquals(TransactionStatus.SUCCESS, processingService.process(
                deposit("D", frozen, "250.00")).getStatus());
        assertEquals(TransactionStatus.SUCCESS, processingService.process(
                transfer("T", other, frozen, "400.00")).getStatus());

        assertBalance(frozen, "5650.00");
        assertBalance(other, "600.00");
    }

    @Test
    void inactiveAccountShouldStillRefuseCredits() {

        String inactive = createAccount("I", "100.00", "INACTIVE");

        assertFailed(processingService.process(
                deposit("D", inactive, "10.00")), "D",
                ErrorCategory.ACCOUNT_INACTIVE);
        assertBalance(inactive, "100.00");
    }

    // --------------------------------------------------------- KYC

    @Test
    void pendingKycShouldRefuseDebitsButAcceptCredits() {

        String account = createAccount("K", "3000.00", "ACTIVE");
        String other = createAccount("O", "3000.00", "ACTIVE");
        setKyc("PENDING");

        assertFailed(processingService.process(
                withdrawal("W", account, "100.00")), "W",
                ErrorCategory.KYC_PENDING);

        // Both accounts belong to the same customer, so the transfer is
        // refused on its debit side.
        assertFailed(processingService.process(
                transfer("T", account, other, "100.00")), "T",
                ErrorCategory.KYC_PENDING);

        assertEquals(TransactionStatus.SUCCESS, processingService.process(
                deposit("D", account, "500.00")).getStatus());

        assertBalance(account, "3500.00");
        assertBalance(other, "3000.00");
    }

    @Test
    void verifiedKycShouldAllowDebitsAgain() {

        String account = createAccount("K", "3000.00", "ACTIVE");
        setKyc("PENDING");
        assertFailed(processingService.process(
                withdrawal("W1", account, "100.00")), "W1",
                ErrorCategory.KYC_PENDING);

        setKyc("VERIFIED");
        assertEquals(TransactionStatus.SUCCESS, processingService.process(
                withdrawal("W2", account, "100.00")).getStatus());
        assertBalance(account, "2900.00");
    }

    @Test
    void frozenIsReportedBeforePendingKyc() {

        String frozen = createAccount("F", "3000.00", "FROZEN");
        setKyc("PENDING");

        assertFailed(processingService.process(
                withdrawal("W", frozen, "1.00")), "W",
                ErrorCategory.ACCOUNT_FROZEN);
    }

    // --------------------------------------------------------- UPI

    @Test
    void upiTransferShouldSucceedUpToTheLimit() {

        String source = createAccount("S", "200000.00", "ACTIVE");
        String destination = createAccount("D", "0.00", "ACTIVE");

        TransactionResult result = processingService.processRequest(
                upi("U1", "TRANSFER", source, destination, "100000.00"));

        assertEquals(TransactionStatus.SUCCESS, result.getStatus());
        assertBalance(source, "100000.00");
        assertBalance(destination, "100000.00");
        assertEquals("UPI", jdbcTemplate.queryForObject(
                "SELECT channel FROM transactions WHERE transaction_id = ?",
                String.class, txId("U1")));
    }

    @Test
    void upiAboveTheLimitShouldBeRejected() {

        String source = createAccount("S", "200000.00", "ACTIVE");
        String destination = createAccount("D", "0.00", "ACTIVE");

        TransactionResult result = processingService.processRequest(
                upi("U2", "TRANSFER", source, destination, "100000.01"));

        assertEquals(TransactionStatus.REJECTED, result.getStatus());
        assertEquals(ErrorCategory.UPI_LIMIT_EXCEEDED, result.getErrorCategory());
        assertBalance(source, "200000.00");
        assertBalance(destination, "0.00");
    }

    @Test
    void upiShouldBeRejectedForDepositsAndWithdrawals() {

        String account = createAccount("A", "1000.00", "ACTIVE");

        TransactionResult deposit = processingService.processRequest(
                upi("U3", "DEPOSIT", null, account, "10.00"));
        TransactionResult withdrawal = processingService.processRequest(
                upi("U4", "WITHDRAWAL", account, null, "10.00"));

        assertEquals(TransactionStatus.REJECTED, deposit.getStatus());
        assertEquals(ErrorCategory.INVALID_CHANNEL, deposit.getErrorCategory());
        assertEquals(TransactionStatus.REJECTED, withdrawal.getStatus());
        assertEquals(ErrorCategory.INVALID_CHANNEL, withdrawal.getErrorCategory());
        assertBalance(account, "1000.00");
    }

    @Test
    void upiTransferFromFrozenAccountShouldFail() {

        String frozen = createAccount("F", "1000.00", "FROZEN");
        String other = createAccount("O", "0.00", "ACTIVE");

        TransactionResult result = processingService.processRequest(
                upi("U5", "TRANSFER", frozen, other, "10.00"));

        assertFailed(result, "U5", ErrorCategory.ACCOUNT_FROZEN);
    }

    private TransactionRequest upi(String idSuffix, String type,
                                   String source, String destination,
                                   String amount) {
        return new TransactionRequest(txId(idSuffix), type, source,
                destination, amount, "UPI");
    }

    private void setKyc(String status) {
        jdbcTemplate.update(
                "UPDATE customers SET kyc_status = ? WHERE customer_id = ?",
                status, customerId);
    }
}
