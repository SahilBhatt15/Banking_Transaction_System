package com.banking.transaction;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class BankingTransactionApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
        // Verifies that the Spring application context loads.
    }

    @Test
    void connectsToCorrectTestDatabase() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class
        );

        assertEquals("banking_test_db", databaseName);
    }

    @Test
    void connectsWithCorrectTestUser() {

        String databaseUser = jdbcTemplate.queryForObject(
                "SELECT current_user", String.class
        );

        assertEquals("banking_test_user", databaseUser);
    }
}