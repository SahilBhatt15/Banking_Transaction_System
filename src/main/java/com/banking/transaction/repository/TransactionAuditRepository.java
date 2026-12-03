package com.banking.transaction.repository;

import com.banking.transaction.model.TransactionAudit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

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
}