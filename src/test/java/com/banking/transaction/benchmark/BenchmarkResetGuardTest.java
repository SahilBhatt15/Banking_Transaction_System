package com.banking.transaction.benchmark;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Safety tests on the test database. The benchmark reset must refuse to
 * run anywhere except banking_benchmark_db, and the benchmark beans
 * must not exist outside the benchmark profile.
 */
@SpringBootTest
@ActiveProfiles("test")
class BenchmarkResetGuardTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ApplicationContext context;

    @Test
    void shouldRefuseToResetNonBenchmarkDatabase() {

        assertEquals("banking_test_db", jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class));

        long accountsBefore = accountCount();

        BenchmarkDataManager manager = new BenchmarkDataManager(jdbcTemplate);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> manager.resetAndSeed(10, 0, new BigDecimal("1.00")));

        assertTrue(exception.getMessage().contains("banking_test_db"));
        assertEquals(accountsBefore, accountCount(),
                "No data may change when the guard refuses");
    }

    @Test
    void shouldNotCreateBenchmarkBeansOutsideBenchmarkProfile() {

        assertTrue(context.getBeansOfType(BenchmarkDataManager.class)
                .isEmpty());
        assertTrue(context.getBeansOfType(BenchmarkRunner.class).isEmpty());
        assertTrue(context.getBeansOfType(BenchmarkCommand.class).isEmpty());
    }

    private long accountCount() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM accounts", Long.class);
        return count == null ? 0L : count;
    }
}
