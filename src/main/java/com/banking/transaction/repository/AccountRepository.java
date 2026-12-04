package com.banking.transaction.repository;

import com.banking.transaction.model.Account;
import com.banking.transaction.model.AccountStatus;
import com.banking.transaction.model.KycStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class AccountRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Account> ACCOUNT_ROW_MAPPER =
            (rs, rowNum) -> new Account(
                    rs.getLong("account_id"),
                    rs.getString("account_number"),
                    rs.getLong("customer_id"),
                    rs.getBigDecimal("balance"),
                    AccountStatus.valueOf(rs.getString("status")),
                    rs.getObject("created_at", OffsetDateTime.class),
                    rs.getObject("updated_at", OffsetDateTime.class)
            );

    public AccountRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Account> findById(long accountId) {

        String sql = """
                SELECT account_id, account_number, customer_id,
                       balance, status, created_at, updated_at
                FROM accounts
                WHERE account_id = ?
                """;

        return jdbcTemplate.query(
                sql, ACCOUNT_ROW_MAPPER, accountId
        ).stream().findFirst();
    }

    public Optional<Account> findByAccountNumber(String accountNumber) {

        String sql = """
                SELECT account_id, account_number, customer_id,
                       balance, status, created_at, updated_at
                FROM accounts
                WHERE account_number = ?
                """;

        return jdbcTemplate.query(
                sql, ACCOUNT_ROW_MAPPER, accountNumber
        ).stream().findFirst();
    }

    public List<Account> findByCustomerId(long customerId) {

        String sql = """
                SELECT account_id, account_number, customer_id,
                       balance, status, created_at, updated_at
                FROM accounts
                WHERE customer_id = ?
                ORDER BY account_id
                """;

        return jdbcTemplate.query(
                sql, ACCOUNT_ROW_MAPPER, customerId
        );
    }

    public List<Account> findAll() {

        String sql = """
                SELECT account_id, account_number, customer_id,
                       balance, status, created_at, updated_at
                FROM accounts
                ORDER BY account_id
                """;

        return jdbcTemplate.query(sql, ACCOUNT_ROW_MAPPER);
    }

    /**
     * Locks the account row (pessimistic lock) and reads it together
     * with the owning customer's KYC status in one statement.
     *
     * <p>FOR UPDATE OF a locks only the account row; the customer row is
     * read with the normal snapshot and is not locked.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Account> findByIdForUpdate(long accountId) {

        String sql = """
                SELECT a.account_id, a.account_number, a.customer_id,
                       a.balance, a.status, a.created_at, a.updated_at,
                       c.kyc_status
                FROM accounts a
                JOIN customers c ON c.customer_id = a.customer_id
                WHERE a.account_id = ?
                FOR UPDATE OF a
                """;

        return jdbcTemplate.query(
                sql, LOCKED_ACCOUNT_ROW_MAPPER, accountId
        ).stream().findFirst();
    }

    private static final RowMapper<Account> LOCKED_ACCOUNT_ROW_MAPPER =
            (rs, rowNum) -> new Account(
                    rs.getLong("account_id"),
                    rs.getString("account_number"),
                    rs.getLong("customer_id"),
                    rs.getBigDecimal("balance"),
                    AccountStatus.valueOf(rs.getString("status")),
                    rs.getObject("created_at", OffsetDateTime.class),
                    rs.getObject("updated_at", OffsetDateTime.class),
                    KycStatus.valueOf(rs.getString("kyc_status"))
            );

    @Transactional(propagation = Propagation.MANDATORY)
    public int updateBalance(long accountId, BigDecimal newBalance) {

        String sql = """
                UPDATE accounts
                SET balance = ?,
                    updated_at = clock_timestamp()
                WHERE account_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                newBalance,
                accountId
        );
    }
}