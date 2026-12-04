package com.banking.transaction.service;

import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggerConfiguration;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks the real log output against assignment section 6.4: each
 * completion line carries the transaction ID, a masked account
 * identifier, operation, result, duration and error category, and
 * never the full account number or a balance.
 */
@ExtendWith(OutputCaptureExtension.class)
class TransactionLoggingIntegrationTest extends ProcessingIntegrationTestSupport {

    private static final String SERVICE_LOGGER = "com.banking.transaction.service";

    private final LoggingSystem loggingSystem =
            LoggingSystem.get(getClass().getClassLoader());

    private LogLevel previousLevel;

    /**
     * Logback levels are JVM-wide. Another cached Spring context, such
     * as the benchmark profile with service logging at ERROR, can leave
     * a different level behind. Set the level this test relies on and
     * restore it afterwards.
     */
    @BeforeEach
    void enableServiceInfoLogging() {
        LoggerConfiguration current =
                loggingSystem.getLoggerConfiguration(SERVICE_LOGGER);
        previousLevel = current == null ? null : current.getConfiguredLevel();
        loggingSystem.setLogLevel(SERVICE_LOGGER, LogLevel.INFO);
    }

    @AfterEach
    void restoreServiceLogging() {
        loggingSystem.setLogLevel(SERVICE_LOGGER, previousLevel);
    }

    @Test
    void successLogShouldContainRequiredFieldsWithMaskedAccount(
            CapturedOutput output) {

        String account = createAccount("LOGOK1", "1000.00", "ACTIVE");

        assertEquals(TransactionStatus.SUCCESS, processingService
                .process(deposit("S1", account, "25.00")).getStatus());

        String line = lineFor(output, txId("S1"));

        assertTrue(line.contains("event=TRANSACTION_COMPLETED"), line);
        assertTrue(line.contains("type=DEPOSIT"), line);
        assertTrue(line.contains("sourceAccount=- "), line);
        assertTrue(line.contains("destinationAccount=" + masked(account)),
                line);
        assertTrue(line.contains("status=SUCCESS"), line);
        assertTrue(line.matches(".*durationMs=\\d+.*"), line);
        assertTrue(line.contains(" INFO "), line);
        assertFalse(output.getAll().contains(account),
                "Full account number must not be logged");
    }

    @Test
    void failureLogShouldNotExposeAccountNumberOrBalance(
            CapturedOutput output) {

        String account = createAccount("LOGFAIL", "850.00", "ACTIVE");

        assertEquals(TransactionStatus.FAILED, processingService
                .process(withdrawal("F1", account, "99999.00")).getStatus());

        String line = lineFor(output, txId("F1"));

        assertTrue(line.contains(" WARN "), line);
        assertTrue(line.contains("status=FAILED"), line);
        assertTrue(line.contains("errorCategory=INSUFFICIENT_BALANCE"), line);
        assertTrue(line.contains("sourceAccount=" + masked(account)), line);

        assertFalse(output.getAll().contains(account),
                "Full account number must not be logged");
        assertFalse(output.getAll().contains("850.00"),
                "Balance must not be logged");

        // The full reason is still kept for investigation.
        assertEquals(1, failureCount("F1"));
    }

    @Test
    void rejectionLogShouldMaskRequestedAccount(CapturedOutput output) {

        String account = createAccount("LOGREJ", "100.00", "ACTIVE");

        assertEquals(TransactionStatus.REJECTED, processingService
                .processRequest(new TransactionRequest(txId("R1"),
                        "WITHDRAWAL", account, null, "-1", "ATM"))
                .getStatus());

        String line = lineFor(output, txId("R1"));

        assertTrue(line.contains("status=REJECTED"), line);
        assertTrue(line.contains("errorCategory=INVALID_AMOUNT"), line);
        assertTrue(line.contains("sourceAccount=" + masked(account)), line);
        assertFalse(output.getAll().contains(account));
    }

    @Test
    void duplicateLogShouldShowOutcomeAndMaskedAccount(
            CapturedOutput output) {

        String account = createAccount("LOGDUP", "100.00", "ACTIVE");

        processingService.process(deposit("D1", account, "5.00"));
        processingService.process(deposit("D1", account, "5.00"));

        String line = output.getAll().lines()
                .filter(l -> l.contains("event=DUPLICATE_TRANSACTION"))
                .filter(l -> l.contains(txId("D1")))
                .findFirst().orElseThrow();

        assertTrue(line.contains("outcome=DUPLICATE_COMPLETED"), line);
        assertTrue(line.contains("status=SUCCESS"), line);
        assertTrue(line.contains("destinationAccount=" + masked(account)),
                line);
        assertFalse(output.getAll().contains(account));
    }

    @Test
    void workerThreadNameShouldAppearInLogLine(CapturedOutput output)
            throws Exception {

        String account = createAccount("LOGTHR", "100.00", "ACTIVE");

        runConcurrently(2, i -> deposit("T" + i, account, "1.00"));

        String line = lineFor(output, txId("T0"));
        assertFalse(line.contains("[           main]"),
                "Expected a worker thread name: " + line);
    }

    // ---------------------------------------------------------------

    private static String masked(String accountNumber) {
        return "****" + accountNumber.substring(accountNumber.length() - 4);
    }

    private static String lineFor(CapturedOutput output,
                                  String transactionId) {

        List<String> lines = output.getAll().lines()
                .filter(l -> l.contains("event=TRANSACTION_COMPLETED"))
                .filter(l -> l.contains("transactionId=" + transactionId + " "))
                .toList();

        assertEquals(1, lines.size(),
                "Expected one completion line for " + transactionId);
        return lines.get(0);
    }
}
