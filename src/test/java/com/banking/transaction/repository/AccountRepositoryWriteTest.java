package com.banking.transaction.repository;

import com.banking.transaction.model.Account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AccountRepositoryWriteTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long accountId;

    @BeforeEach
    void setUp() {

        assertEquals(
                "banking_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                )
        );

        assertEquals(
                "banking_test_user",
                jdbcTemplate.queryForObject(
                        "SELECT current_user",
                        String.class
                )
        );

        Long customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Write Test Customer",
                UUID.randomUUID() + "@test.com"
        );

        accountId = jdbcTemplate.queryForObject(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                RETURNING account_id
                """,
                Long.class,
                "WRITE-TEST-001",
                customerId,
                new BigDecimal("10000.00"),
                "ACTIVE"
        );
    }

    @Test
    void shouldFindAndLockExistingAccount() {

        Optional<Account> result =
                accountRepository.findByIdForUpdate(accountId);

        assertTrue(result.isPresent());

        assertEquals(accountId, result.get().getAccountId());

        assertEquals(
                new BigDecimal("10000.00"),
                result.get().getBalance()
        );
    }

    @Test
    void shouldUpdateAccountBalance() {

        accountRepository.findByIdForUpdate(accountId);

        int updatedRows = accountRepository.updateBalance(
                accountId,
                new BigDecimal("7500.25")
        );

        assertEquals(1, updatedRows);

        Account updatedAccount = accountRepository
                .findById(accountId)
                .orElseThrow();

        assertEquals(
                new BigDecimal("7500.25"),
                updatedAccount.getBalance()
        );
    }

    @Test
    void shouldReturnEmptyForMissingAccount() {

        Optional<Account> result =
                accountRepository.findByIdForUpdate(-1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldReturnZeroWhenUpdatingMissingAccount() {

        int updatedRows = accountRepository.updateBalance(
                -1L,
                new BigDecimal("500.00")
        );

        assertEquals(0, updatedRows);
    }
}