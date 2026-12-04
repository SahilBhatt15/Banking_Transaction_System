package com.banking.transaction.repository;

import com.banking.transaction.model.TransactionAudit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TransactionAuditRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<TransactionAudit> AUDIT_ROW_MAPPER =
            (rs, rowNum) -> new TransactionAudit(
                    rs.getLong("audit_id"),
                    rs.getLong("transaction_id"),
                    rs.getString("event_type"),
                    rs.getString("thread_name"),
                    rs.getString("result"),
                    rs.getLong("duration_ms"),
                    rs.getString("message"),
                    rs.getObject("created_at", OffsetDateTime.class)
            );

    public TransactionAuditRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<TransactionAudit> findById(long auditId) {

        String sql = """
                SELECT *
                FROM transaction_audit
                WHERE audit_id = ?
                """;

        return jdbcTemplate.query(
                sql, AUDIT_ROW_MAPPER, auditId
        ).stream().findFirst();
    }

    public List<TransactionAudit> findByTransactionId(long transactionId) {

        String sql = """
                SELECT *
                FROM transaction_audit
                WHERE transaction_id = ?
                ORDER BY created_at, audit_id
                """;

        return jdbcTemplate.query(
                sql, AUDIT_ROW_MAPPER, transactionId
        );
    }

    public long count() {

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transaction_audit",
                Long.class
        );

        return total == null ? 0L : total;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long insertAudit(
            long transactionId,
            String eventType,
            String threadName,
            String result,
            long durationMs,
            String message) {

        String sql = """
                INSERT INTO transaction_audit (
                    transaction_id,
                    event_type,
                    thread_name,
                    result,
                    duration_ms,
                    message
                )
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING audit_id
                """;

        Long generatedId = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                transactionId,
                eventType,
                threadName,
                result,
                durationMs,
                message
        );

        if (generatedId == null) {
            throw new IllegalStateException(
                    "Failed to retrieve generated audit ID"
            );
        }

        return generatedId;
    }
}