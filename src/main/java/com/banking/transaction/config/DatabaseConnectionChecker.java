package com.banking.transaction.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseConnectionChecker implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(DatabaseConnectionChecker.class);

    private final JdbcTemplate jdbcTemplate;

    public DatabaseConnectionChecker(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class
        );

        String databaseUser = jdbcTemplate.queryForObject(
                "SELECT current_user", String.class
        );

        logger.info("Database connection successful");
        logger.info("Connected database: {}", databaseName);
        logger.info("Connected database user: {}", databaseUser);
    }
}