package com.banking.transaction.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Reading the log lines of one transaction from the log file (ADR-028).
 * No database: the JDBC template is mocked.
 */
class TransactionTraceTest {

    @TempDir
    Path dir;

    @Test
    void shouldReturnOnlyLinesOfThatTransactionInOrder() throws Exception {

        Path log = dir.resolve("ui.log");
        Files.writeString(log, String.join("\n",
                "10:00 INFO event=UI_TRANSACTION_RECEIVED requestId=UIREQ-1 transactionId=UI-1 type=WITHDRAWAL",
                "10:00 INFO event=UI_TRANSACTION_RECEIVED requestId=UIREQ-2 transactionId=UI-10 type=DEPOSIT",
                "10:00 INFO event=TRANSACTION_CLAIM transactionId=UI-1 outcome=CLAIMED",
                "10:00 INFO event=SOMETHING_ELSE",
                "10:00 INFO event=TRANSACTION_COMPLETED transactionId=UI-1 type=WITHDRAWAL status=SUCCESS",
                "10:00 INFO event=X transactionId=UI-1"),
                StandardCharsets.UTF_8);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);

        List<String> lines = new TransactionTrace(jdbc, log.toString())
                .logLines("UI-1");

        // UI-10 starts with UI-1 but is another transaction.
        assertEquals(4, lines.size(), lines.toString());
        assertTrue(lines.get(0).contains("UI_TRANSACTION_RECEIVED requestId=UIREQ-1"));
        assertTrue(lines.get(1).contains("TRANSACTION_CLAIM"));
        assertTrue(lines.get(2).contains("TRANSACTION_COMPLETED"));
        assertTrue(lines.get(3).endsWith("transactionId=UI-1"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void shouldReturnNothingWithoutLogFile() {

        JdbcTemplate jdbc = mock(JdbcTemplate.class);

        assertEquals(List.of(), new TransactionTrace(jdbc, "")
                .logLines("UI-1"));
        assertEquals(List.of(), new TransactionTrace(jdbc,
                dir.resolve("missing.log").toString()).logLines("UI-1"));
    }

    @Test
    void shouldRejectInvalidTransactionId() {

        TransactionTrace trace = new TransactionTrace(mock(JdbcTemplate.class), "");

        assertThrows(IllegalArgumentException.class, () -> trace.trace(""));
        assertThrows(IllegalArgumentException.class, () -> trace.trace("A\nB"));
        assertThrows(IllegalArgumentException.class,
                () -> trace.trace("X".repeat(101)));
    }
}
