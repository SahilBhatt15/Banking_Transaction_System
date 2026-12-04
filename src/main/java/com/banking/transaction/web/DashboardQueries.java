package com.banking.transaction.web;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Read-only queries behind the presentation UI (ADR-024).
 *
 * <p>Every value comes from the database; nothing is cached, so the UI
 * always shows the committed state.
 */
@Component
@Profile("ui")
public class DashboardQueries {

    static final int MAX_ROWS = 100;

    private static final Set<String> STATUSES =
            Set.of("PROCESSING", "SUCCESS", "FAILED", "REJECTED");

    private final JdbcTemplate jdbcTemplate;

    public DashboardQueries(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Totals for the summary cards. */
    public Map<String, Object> summary() {

        Map<String, Object> summary = new LinkedHashMap<>(
                jdbcTemplate.queryForMap("""
                        SELECT current_database() AS database,
                               (SELECT COUNT(*) FROM customers) AS customers,
                               COUNT(*) AS accounts,
                               COUNT(*) FILTER (WHERE status = 'ACTIVE')
                                   AS active_accounts,
                               COALESCE(SUM(balance), 0) AS total_balance,
                               COUNT(*) FILTER (WHERE balance < 0)
                                   AS negative_balances
                        FROM accounts
                        """));

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String status : List.of(
                "SUCCESS", "FAILED", "REJECTED", "PROCESSING")) {
            byStatus.put(status, 0L);
        }
        jdbcTemplate.query(
                "SELECT status, COUNT(*) FROM transactions GROUP BY status",
                rs -> {
                    byStatus.put(rs.getString(1), rs.getLong(2));
                });
        summary.put("transactions_by_status", byStatus);
        summary.put("transactions", byStatus.values().stream()
                .mapToLong(Long::longValue).sum());
        return summary;
    }

    /**
     * Accounts ordered by account number.
     *
     * @param prefix optional account number prefix, case-insensitive
     */
    public List<Map<String, Object>> accounts(String prefix) {
        return jdbcTemplate.queryForList("""
                SELECT a.account_number,
                       a.status,
                       a.balance,
                       a.customer_id,
                       c.full_name AS customer_name,
                       c.kyc_status,
                       a.updated_at
                FROM accounts a
                JOIN customers c ON c.customer_id = a.customer_id
                WHERE starts_with(a.account_number, UPPER(?))
                ORDER BY a.account_number
                LIMIT ?
                """, prefix == null ? "" : prefix.trim(), MAX_ROWS);
    }

    /**
     * Most recent transactions, newest first.
     *
     * <p>FAILED and REJECTED rows may have no linked account, so the
     * requested account number and amount are shown for them.
     *
     * @param status  optional status filter
     * @param account optional account number; matches either side
     * @throws IllegalArgumentException for an unknown status
     */
    public List<Map<String, Object>> transactions(String status,
                                                  String account) {

        String statusFilter = blankToNull(status);
        if (statusFilter != null && !STATUSES.contains(statusFilter)) {
            throw new IllegalArgumentException("Unknown status");
        }
        String accountFilter = blankToNull(account);
        if (accountFilter != null) {
            accountFilter = accountFilter.toUpperCase();
        }

        return jdbcTemplate.queryForList("""
                SELECT t.transaction_id,
                       t.transaction_type,
                       COALESCE(sa.account_number,
                                t.requested_source_account)
                           AS source_account,
                       COALESCE(da.account_number,
                                t.requested_destination_account)
                           AS destination_account,
                       COALESCE(t.amount::text, t.requested_amount)
                           AS amount,
                       t.channel,
                       t.status,
                       f.error_category,
                       t.created_at,
                       t.processed_at
                FROM transactions t
                LEFT JOIN accounts sa
                       ON sa.account_id = t.source_account_id
                LEFT JOIN accounts da
                       ON da.account_id = t.destination_account_id
                LEFT JOIN LATERAL (
                    SELECT ft.error_category
                    FROM failed_transactions ft
                    WHERE ft.transaction_id = t.id
                    ORDER BY ft.failure_id DESC
                    LIMIT 1
                ) f ON TRUE
                WHERE (CAST(? AS text) IS NULL OR t.status = ?)
                  AND (CAST(? AS text) IS NULL
                       OR sa.account_number = ?
                       OR da.account_number = ?
                       OR t.requested_source_account = ?
                       OR t.requested_destination_account = ?)
                ORDER BY t.id DESC
                LIMIT ?
                """,
                statusFilter, statusFilter,
                accountFilter, accountFilter, accountFilter,
                accountFilter, accountFilter,
                MAX_ROWS);
    }

    public BigDecimal balanceOf(String accountNumber) {
        return jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE account_number = ?",
                BigDecimal.class, accountNumber);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
