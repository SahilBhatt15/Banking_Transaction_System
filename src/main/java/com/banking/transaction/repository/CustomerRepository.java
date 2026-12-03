package com.banking.transaction.repository;

import com.banking.transaction.model.Customer;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class CustomerRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Customer> CUSTOMER_ROW_MAPPER =
            (rs, rowNum) -> new Customer(
                    rs.getLong("customer_id"),
                    rs.getString("full_name"),
                    rs.getString("email"),
                    rs.getObject("created_at", OffsetDateTime.class)
            );

    public CustomerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Customer> findById(long customerId) {

        String sql = """
                SELECT customer_id, full_name, email, created_at
                FROM customers
                WHERE customer_id = ?
                """;

        return jdbcTemplate.query(
                sql, CUSTOMER_ROW_MAPPER, customerId
        ).stream().findFirst();
    }

    public List<Customer> findAll() {

        String sql = """
                SELECT customer_id, full_name, email, created_at
                FROM customers
                ORDER BY customer_id
                """;

        return jdbcTemplate.query(sql, CUSTOMER_ROW_MAPPER);
    }
}