package com.banking.transaction.repository;

import com.banking.transaction.model.Customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long customerId;

    @BeforeEach
    void setUp() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class
        );

        String databaseUser = jdbcTemplate.queryForObject(
                "SELECT current_user", String.class
        );

        assertEquals("banking_test_db", databaseName);
        assertEquals("banking_test_user", databaseUser);

        customerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class,
                "Test Customer",
                "test.customer@example.com"
        );
    }

    @Test
    void shouldFindCustomerById() {

        Optional<Customer> result =
                customerRepository.findById(customerId);

        assertTrue(result.isPresent());

        Customer customer = result.orElseThrow();

        assertEquals(customerId, customer.getCustomerId());
        assertEquals("Test Customer", customer.getFullName());
        assertEquals(
                "test.customer@example.com",
                customer.getEmail()
        );

        assertNotNull(customer.getCreatedAt());
    }

    @Test
    void shouldReturnEmptyForNonExistingCustomer() {

        Optional<Customer> result =
                customerRepository.findById(-1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindAllCustomers() {

        List<Customer> customers =
                customerRepository.findAll();

        assertFalse(customers.isEmpty());

        assertTrue(
                customers.stream().anyMatch(
                        customer ->
                                customer.getCustomerId() == customerId
                )
        );
    }
}