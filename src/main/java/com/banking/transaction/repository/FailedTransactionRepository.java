package com.banking.transaction.repository;

import com.banking.transaction.model.FailedTransaction;
import com.banking.transaction.model.ErrorCategory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FailedTransactionRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<FailedTransaction> FAILURE_ROW_MAPPER =
            (rs, rowNum) -> new FailedTransaction(
                    rs.getLong("failure_id"),
                    rs.getLong("transaction_id"),
                    ErrorCategory.valueOf(rs.getString("error_category")),
                    rs.getString("failure_reason"),
                    rs.getObject("created_at", OffsetDateTime.class)
            );

    public FailedTransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<FailedTransaction> findById(long failureId) {

        String sql = """
                SELECT *
                FROM failed_transactions
                WHERE failure_id = ?
                """;

        return jdbcTemplate.query(
                sql, FAILURE_ROW_MAPPER, failureId
        ).stream().findFirst();
    }

    public List<FailedTransaction> findByTransactionId(long transactionId) {

        String sql = """
                SELECT *
                FROM failed_transactions
                WHERE transaction_id = ?
                ORDER BY failure_id
                """;

        return jdbcTemplate.query(
                sql, FAILURE_ROW_MAPPER, transactionId
        );
    }

    public List<FailedTransaction> findByErrorCategory(ErrorCategory category) {

        String sql = """
                SELECT *
                FROM failed_transactions
                WHERE error_category = ?
                ORDER BY failure_id
                """;

        return jdbcTemplate.query(
                sql, FAILURE_ROW_MAPPER, category.name()
        );
    }

    public long count() {

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM failed_transactions",
                Long.class
        );

        return total == null ? 0L : total;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long insertFailure(
            long transactionId,
            ErrorCategory errorCategory,
            String failureReason) {

        String sql = """
                INSERT INTO failed_transactions (
                    transaction_id,
                    error_category,
                    failure_reason
                )
                VALUES (?, ?, ?)
                RETURNING failure_id
                """;

        Long generatedId = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                transactionId,
                errorCategory.name(),
                failureReason
        );

        if (generatedId == null) {
            throw new IllegalStateException(
                    "Failed to retrieve generated failure ID"
            );
        }

        return generatedId;
    }
}