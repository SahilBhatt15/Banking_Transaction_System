package com.banking.transaction.repository;

import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionStatus;
import com.banking.transaction.model.ValidatedTransaction;
import com.banking.transaction.util.TransactionConstants;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TransactionRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Transaction> TRANSACTION_ROW_MAPPER =
            (rs, rowNum) -> new Transaction(
                    rs.getLong("id"),
                    rs.getString("transaction_id"),
                    rs.getString("transaction_type"),
                    rs.getObject("source_account_id", Long.class),
                    rs.getObject("destination_account_id", Long.class),
                    rs.getString("requested_source_account"),
                    rs.getString("requested_destination_account"),
                    rs.getString("requested_amount"),
                    rs.getBigDecimal("amount"),
                    rs.getString("channel"),
                    TransactionStatus.valueOf(rs.getString("status")),
                    rs.getObject("created_at", OffsetDateTime.class),
                    rs.getObject("processed_at", OffsetDateTime.class)
            );

    public TransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Transaction> findById(long id) {

        String sql = """
                SELECT *
                FROM transactions
                WHERE id = ?
                """;

        return jdbcTemplate.query(
                sql, TRANSACTION_ROW_MAPPER, id
        ).stream().findFirst();
    }

    public Optional<Transaction> findByTransactionId(String transactionId) {

        String sql = """
                SELECT *
                FROM transactions
                WHERE transaction_id = ?
                """;

        return jdbcTemplate.query(
                sql, TRANSACTION_ROW_MAPPER, transactionId
        ).stream().findFirst();
    }

    public List<Transaction> findByAccountId(long accountId) {

        String sql = """
                SELECT *
                FROM transactions
                WHERE source_account_id = ?
                   OR destination_account_id = ?
                ORDER BY created_at DESC, id DESC
                """;

        return jdbcTemplate.query(
                sql, TRANSACTION_ROW_MAPPER, accountId, accountId
        );
    }

    public List<Transaction> findByStatus(TransactionStatus status) {

        String sql = """
                SELECT *
                FROM transactions
                WHERE status = ?
                ORDER BY id
                """;

        return jdbcTemplate.query(
                sql, TRANSACTION_ROW_MAPPER, status.name()
        );
    }

    public long count() {

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions",
                Long.class
        );

        return total == null ? 0L : total;
    }

    /**
     * Atomically claims an external transaction ID for a validated
     * request by inserting a PROCESSING row.
     *
     * <p>ON CONFLICT DO NOTHING means a duplicate ID never raises
     * an exception, so the surrounding PostgreSQL transaction is
     * not aborted. When another transaction is inserting the same
     * ID concurrently, PostgreSQL waits for it to finish and then
     * reports a conflict only if that transaction committed.
     *
     * <p>Validated values are stored at claim time so that a later
     * duplicate request can be compared exactly.
     *
     * @return the generated internal ID, or empty if the transaction
     *         ID already exists
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Long> claimTransactionId(ValidatedTransaction transaction) {

        String sql = """
                INSERT INTO transactions (
                    transaction_id,
                    transaction_type,
                    requested_source_account,
                    requested_destination_account,
                    requested_amount,
                    amount,
                    channel,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, 'PROCESSING')
                ON CONFLICT (transaction_id) DO NOTHING
                RETURNING id
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("id"),
                transaction.getTransactionId(),
                transaction.getTransactionType().name(),
                transaction.getSourceAccountNumber(),
                transaction.getDestinationAccountNumber(),
                transaction.getAmount().toPlainString(),
                transaction.getAmount(),
                transaction.getChannel().name()
        ).stream().findFirst();
    }

    /**
     * Records a request that failed input validation as REJECTED.
     *
     * <p>transaction_id is deliberately stored as NULL (ADR-020). An
     * invalid request does not claim its ID, so it can never conflict
     * with the UNIQUE constraint, and a corrected request can reuse
     * the ID. Raw fields are sanitized and length-limited.
     *
     * @return the generated internal ID
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public long insertRejectedTransaction(TransactionRequest request) {

        String sql = """
                INSERT INTO transactions (
                    transaction_id,
                    transaction_type,
                    requested_source_account,
                    requested_destination_account,
                    requested_amount,
                    channel,
                    status,
                    processed_at
                )
                VALUES (NULL, ?, ?, ?, ?, ?, 'REJECTED', clock_timestamp())
                RETURNING id
                """;

        Long generatedId = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                request == null ? null : safeText(
                        request.getTransactionType(),
                        TransactionConstants.MAX_TRANSACTION_TYPE_LENGTH),
                request == null ? null : safeText(
                        request.getSourceAccountNumber(),
                        TransactionConstants.MAX_REQUESTED_ACCOUNT_LENGTH),
                request == null ? null : safeText(
                        request.getDestinationAccountNumber(),
                        TransactionConstants.MAX_REQUESTED_ACCOUNT_LENGTH),
                request == null ? null : safeText(
                        request.getAmount(),
                        TransactionConstants.MAX_REQUESTED_AMOUNT_LENGTH),
                request == null ? null : safeText(
                        request.getChannel(),
                        TransactionConstants.MAX_CHANNEL_LENGTH)
        );

        if (generatedId == null) {
            throw new IllegalStateException(
                    "Failed to retrieve generated transaction ID"
            );
        }

        return generatedId;
    }

    /**
     * Returns the raw value with every control character (including NUL,
     * CR and LF) replaced and its length limited. Used for values that
     * are written into log lines and failure messages, to prevent log
     * injection.
     */
    public static String sanitizeForRecord(String value, int maximumLength) {

        if (value == null) {
            return null;
        }

        return safeText(value.replaceAll("\\p{Cntrl}", "�"),
                maximumLength);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long insertProcessingTransaction(TransactionRequest request) {

        String sql = """
                INSERT INTO transactions (
                    transaction_id,
                    transaction_type,
                    requested_source_account,
                    requested_destination_account,
                    requested_amount,
                    channel,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'PROCESSING')
                RETURNING id
                """;

        Long generatedId = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                request == null
                        ? null
                        : normalizeTransactionId(
                                request.getTransactionId()),
                request == null
                        ? null
                        : safeText(
                                request.getTransactionType(),
                                TransactionConstants.MAX_TRANSACTION_TYPE_LENGTH),
                request == null
                        ? null
                        : safeText(
                                request.getSourceAccountNumber(),
                                TransactionConstants.MAX_REQUESTED_ACCOUNT_LENGTH),
                request == null
                        ? null
                        : safeText(
                                request.getDestinationAccountNumber(),
                                TransactionConstants.MAX_REQUESTED_ACCOUNT_LENGTH),
                request == null
                        ? null
                        : request.getAmount() == null
                                ? null
                                : request.getAmount().replace("\u0000", "\uFFFD"),
                request == null
                        ? null
                        : safeText(
                                request.getChannel(),
                                TransactionConstants.MAX_CHANNEL_LENGTH)
        );

        if (generatedId == null) {
            throw new IllegalStateException(
                    "Failed to retrieve generated transaction ID"
            );
        }

        return generatedId;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int updateValidatedDetails(
            long id,
            ValidatedTransaction transaction,
            Long sourceAccountId,
            Long destinationAccountId) {

        String sql = """
                UPDATE transactions
                SET transaction_type = ?,
                    source_account_id = ?,
                    destination_account_id = ?,
                    amount = ?,
                    channel = ?
                WHERE id = ?
                  AND status = 'PROCESSING'
                """;

        return jdbcTemplate.update(
                sql,
                transaction.getTransactionType().name(),
                sourceAccountId,
                destinationAccountId,
                transaction.getAmount(),
                transaction.getChannel().name(),
                id
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int updateFinalStatus(
            long id,
            TransactionStatus status) {

        if (status == null
                || status == TransactionStatus.PROCESSING) {

            throw new IllegalArgumentException(
                    "A valid final transaction status is required"
            );
        }

        String sql = """
                UPDATE transactions
                SET status = ?,
                    processed_at = clock_timestamp()
                WHERE id = ?
                  AND status = 'PROCESSING'
                """;

        return jdbcTemplate.update(
                sql,
                status.name(),
                id
        );
    }

    private String normalizeTransactionId(String value) {

        if (value == null) {
            return null;
        }

        String normalized = value.strip();

        if (normalized.isEmpty()
                || normalized.indexOf('\u0000') >= 0
                || normalized.length()
                > TransactionConstants.MAX_TRANSACTION_ID_LENGTH) {

            return null;
        }

        return normalized;
    }

    private static String safeText(String value, int maximumLength) {

        if (value == null) {
            return null;
        }

        String sanitized = value.replace('\u0000', '\uFFFD');

        int characterCount = sanitized.codePointCount(
                0, sanitized.length()
        );

        if (characterCount <= maximumLength) {
            return sanitized;
        }

        int endIndex = sanitized.offsetByCodePoints(
                0, maximumLength - 1
        );

        return sanitized.substring(0, endIndex) + "…";
    }
}