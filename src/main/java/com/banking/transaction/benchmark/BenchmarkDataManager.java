package com.banking.transaction.benchmark;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Resets and seeds the benchmark database so that every run starts
 * from an identical state (ADR-017, ADR-022).
 *
 * <p>Safety layers against touching development or test data:
 * <ol>
 *   <li>The bean exists only in the benchmark profile.</li>
 *   <li>Before any change, current_database() must equal
 *       banking_benchmark_db, or the reset is refused.</li>
 *   <li>Only banking_benchmark_user has the TRUNCATE privilege
 *       (database/permissions.sql).</li>
 * </ol>
 */
@Component
@Profile("benchmark")
public class BenchmarkDataManager {

    private static final Logger log =
            LoggerFactory.getLogger(BenchmarkDataManager.class);

    public static final String BENCHMARK_DATABASE = "banking_benchmark_db";
    public static final String ACCOUNT_PREFIX = "BMK";

    private static final int ACCOUNTS_PER_CUSTOMER = 10;

    private final JdbcTemplate jdbcTemplate;

    public BenchmarkDataManager(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate);
    }

    /**
     * Deletes all benchmark data and creates fresh accounts.
     *
     * @param accountCount   total accounts to create (at least 2)
     * @param inactiveCount  how many of them are INACTIVE (the first ones)
     * @param initialBalance starting balance of every account
     * @return account numbers in creation order
     * @throws IllegalStateException if not connected to the benchmark DB
     */
    public List<String> resetAndSeed(int accountCount,
                                     int inactiveCount,
                                     BigDecimal initialBalance) {

        if (accountCount < 2 || inactiveCount < 0
                || inactiveCount > accountCount - 2) {
            throw new IllegalArgumentException(
                    "Need at least 2 accounts and 2 active accounts");
        }
        Objects.requireNonNull(initialBalance, "initialBalance");

        requireBenchmarkDatabase();

        jdbcTemplate.execute("""
                TRUNCATE TABLE
                    failed_transactions,
                    transaction_audit,
                    transactions,
                    accounts,
                    customers
                """);

        int customerCount =
                (accountCount + ACCOUNTS_PER_CUSTOMER - 1)
                        / ACCOUNTS_PER_CUSTOMER;
        List<Long> customerIds = new ArrayList<>(customerCount);

        for (int c = 0; c < customerCount; c++) {
            customerIds.add(jdbcTemplate.queryForObject(
                    """
                    INSERT INTO customers (full_name, email)
                    VALUES (?, ?)
                    RETURNING customer_id
                    """,
                    Long.class,
                    "Benchmark Customer " + c,
                    "benchmark-" + c + "@example.test"));
        }

        List<String> accountNumbers = new ArrayList<>(accountCount);
        List<Object[]> rows = new ArrayList<>(accountCount);

        for (int a = 0; a < accountCount; a++) {
            String accountNumber = ACCOUNT_PREFIX + String.format("%06d", a);
            accountNumbers.add(accountNumber);
            rows.add(new Object[]{
                    accountNumber,
                    customerIds.get(a / ACCOUNTS_PER_CUSTOMER),
                    initialBalance,
                    a < inactiveCount ? "INACTIVE" : "ACTIVE"
            });
        }

        jdbcTemplate.batchUpdate(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                """,
                rows);

        log.info("event=BENCHMARK_RESET database={} accounts={} "
                        + "inactive={} initialBalance={}",
                BENCHMARK_DATABASE, accountCount, inactiveCount,
                initialBalance);

        return List.copyOf(accountNumbers);
    }

    public BigDecimal totalBalance() {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(balance), 0) FROM accounts",
                BigDecimal.class);
    }

    public BigDecimal successfulAmount(String transactionType) {
        return jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(amount), 0) FROM transactions
                WHERE status = 'SUCCESS' AND transaction_type = ?
                """,
                BigDecimal.class, transactionType);
    }

    public long countByStatus(String status) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE status = ?",
                Long.class, status);
        return count == null ? 0L : count;
    }

    public long negativeBalanceCount() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM accounts WHERE balance < 0",
                Long.class);
        return count == null ? 0L : count;
    }

    /**
     * Refuses to continue unless connected to the benchmark database.
     */
    public void requireBenchmarkDatabase() {

        String database = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class);

        if (!BENCHMARK_DATABASE.equals(database)) {
            throw new IllegalStateException(
                    "Refusing benchmark reset: connected to '" + database
                            + "', expected '" + BENCHMARK_DATABASE + "'");
        }
    }
}
