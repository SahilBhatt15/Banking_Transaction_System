package com.banking.transaction.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Follows one transaction from the UI request to the database rows
 * (ADR-028): the transactions row, its audit and failure rows, the
 * accounts involved, and the application log lines that mention the
 * transaction ID.
 */
@Component
@Profile("ui")
public class TransactionTrace {

    /** Only the end of the log file is searched. */
    private static final long MAX_LOG_BYTES = 8L * 1024 * 1024;
    private static final int MAX_LOG_LINES = 100;

    private final JdbcTemplate jdbc;
    private final Path logFile;

    public TransactionTrace(JdbcTemplate jdbc,
                            @Value("${logging.file.name:}") String logFile) {
        this.jdbc = jdbc;
        this.logFile = logFile.isBlank() ? null : Path.of(logFile);
    }

    public Map<String, Object> trace(String transactionId) {
        if (transactionId == null || transactionId.isBlank()
                || transactionId.length() > 100
                || transactionId.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("transactionId is not valid");
        }
        String id = transactionId.strip();

        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT t.id AS internal_id, t.transaction_id,
                       t.transaction_type, t.status, t.channel,
                       t.requested_amount, t.amount,
                       t.requested_source_account, t.requested_destination_account,
                       t.source_account_id, t.destination_account_id,
                       t.created_at, t.processed_at,
                       ROUND(EXTRACT(EPOCH FROM (t.processed_at - t.created_at))
                             * 1000, 1) AS processing_ms
                FROM transactions t
                WHERE t.transaction_id = ?
                """, id);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("transactionId", id);
        result.put("found", !rows.isEmpty());
        if (!rows.isEmpty()) {
            Map<String, Object> row = rows.get(0);
            long internalId = ((Number) row.get("internal_id")).longValue();
            result.put("transaction", row);
            result.put("audit", jdbc.queryForList("""
                    SELECT event_type, result, thread_name, duration_ms,
                           message, created_at
                    FROM transaction_audit
                    WHERE transaction_id = ?
                    ORDER BY audit_id
                    """, internalId));
            result.put("failures", jdbc.queryForList("""
                    SELECT error_category, failure_reason, created_at
                    FROM failed_transactions
                    WHERE transaction_id = ?
                    ORDER BY failure_id
                    """, internalId));
            result.put("accounts", jdbc.queryForList("""
                    SELECT a.account_number, a.status, a.balance,
                           c.customer_id, c.full_name AS customer_name,
                           c.kyc_status
                    FROM accounts a
                    JOIN customers c ON c.customer_id = a.customer_id
                    WHERE a.account_number IN (?, ?)
                    ORDER BY a.account_number
                    """, row.get("requested_source_account"),
                    row.get("requested_destination_account")));
        }
        result.put("logFile", logFile == null ? null : logFile.toString());
        result.put("logLines", logLines(id));
        return result;
    }

    /** Log lines that contain the transaction ID, oldest first. */
    List<String> logLines(String transactionId) {
        if (logFile == null || !Files.isRegularFile(logFile)) {
            return List.of();
        }
        String needle = "transactionId=" + transactionId + " ";
        String needleAtEnd = "transactionId=" + transactionId;
        List<String> lines = new ArrayList<>();
        try (RandomAccessFile file = new RandomAccessFile(logFile.toFile(), "r")) {
            long length = file.length();
            long start = Math.max(0, length - MAX_LOG_BYTES);
            byte[] bytes = new byte[(int) (length - start)];
            file.seek(start);
            file.readFully(bytes);
            String text = new String(bytes, StandardCharsets.UTF_8);
            for (String line : text.split("\\R")) {
                if (line.contains(needle) || line.endsWith(needleAtEnd)) {
                    lines.add(line);
                    if (lines.size() > MAX_LOG_LINES) {
                        lines.remove(0);
                    }
                }
            }
        } catch (IOException exception) {
            return List.of("Log file could not be read: "
                    + exception.getClass().getSimpleName());
        }
        return lines;
    }
}
