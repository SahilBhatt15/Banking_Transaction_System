package com.banking.transaction.repository;

import com.banking.transaction.model.Account;
import com.banking.transaction.model.AccountStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long customerId;
    private long activeAccountId;
    private long inactiveAccountId;

    @BeforeEach
    void setUp() {

        assertEquals(
                "banking_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()", String.class
                )
        );

        assertEquals(
                "banking_test_user",
                jdbcTemplate.queryForObject(
                        "SELECT current_user", String.class
                )
        );

        customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Account Test Customer",
                "account.test@example.com"
        );

        activeAccountId = jdbcTemplate.queryForObject(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                RETURNING account_id
                """,
                Long.class,
                "TEST-ACC-001",
                customerId,
                new BigDecimal("10000.25"),
                "ACTIVE"
        );

        inactiveAccountId = jdbcTemplate.queryForObject(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, ?, ?)
                RETURNING account_id
                """,
                Long.class,
                "TEST-ACC-002",
                customerId,
                new BigDecimal("5000.00"),
                "INACTIVE"
        );
    }

    @Test
    void shouldFindAccountById() {

        Account account = accountRepository
                .findById(activeAccountId)
                .orElseThrow();

        assertEquals(activeAccountId, account.getAccountId());
        assertEquals("TEST-ACC-001", account.getAccountNumber());
        assertEquals(customerId, account.getCustomerId());
        assertNotNull(account.getCreatedAt());
        assertNotNull(account.getUpdatedAt());
    }

    @Test
    void shouldFindAccountByAccountNumber() {

        Account account = accountRepository
                .findByAccountNumber("TEST-ACC-001")
                .orElseThrow();

        assertEquals(activeAccountId, account.getAccountId());
    }

    @Test
    void shouldPreserveBalancePrecision() {

        Account account = accountRepository
                .findById(activeAccountId)
                .orElseThrow();

        assertEquals(
                new BigDecimal("10000.25"),
                account.getBalance()
        );
    }

    @Test
    void shouldIdentifyActiveAndInactiveAccounts() {

        Account activeAccount = accountRepository
                .findById(activeAccountId)
                .orElseThrow();

        Account inactiveAccount = accountRepository
                .findById(inactiveAccountId)
                .orElseThrow();

        assertEquals(AccountStatus.ACTIVE, activeAccount.getStatus());
        assertEquals(AccountStatus.INACTIVE, inactiveAccount.getStatus());

        assertTrue(activeAccount.isActive());
        assertFalse(inactiveAccount.isActive());
    }

    @Test
    void shouldFindAccountsByCustomerId() {

        List<Account> accounts =
                accountRepository.findByCustomerId(customerId);

        assertEquals(2, accounts.size());
        assertEquals(activeAccountId, accounts.get(0).getAccountId());
        assertEquals(inactiveAccountId, accounts.get(1).getAccountId());
    }

    @Test
    void shouldReturnEmptyForNonExistingAccount() {

        assertTrue(accountRepository.findById(-1L).isEmpty());

        assertTrue(
                accountRepository
                        .findByAccountNumber("NON-EXISTING")
                        .isEmpty()
        );
    }

    @Test
    void shouldFindAllAccounts() {

        List<Account> accounts = accountRepository.findAll();

        assertTrue(accounts.stream().anyMatch(
                account -> account.getAccountId() == activeAccountId
        ));

        assertTrue(accounts.stream().anyMatch(
                account -> account.getAccountId() == inactiveAccountId
        ));
    }
}