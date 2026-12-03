package com.banking.transaction.repository;

import com.banking.transaction.model.Transaction;
import com.banking.transaction.model.TransactionStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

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
}