package com.banking.transaction.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks that the test database has the indexes defined in schema.sql
 * and in database/migrations, so query plans measured elsewhere are
 * reproducible against the same schema.
 */
@SpringBootTest
@ActiveProfiles("test")
class SchemaIndexTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldHaveRequestedAccountPartialIndexes() {

        assertPartialIndex("idx_transactions_requested_source",
                "requested_source_account",
                "source_account_id IS NULL");

        assertPartialIndex("idx_transactions_requested_destination",
                "requested_destination_account",
                "destination_account_id IS NULL");
    }

    private void assertPartialIndex(String name, String column,
                                    String predicate) {

        List<String> definitions = jdbcTemplate.queryForList(
                """
                SELECT indexdef FROM pg_indexes
                WHERE schemaname = 'public'
                  AND tablename = 'transactions'
                  AND indexname = ?
                """,
                String.class, name);

        assertEquals(1, definitions.size(),
                name + " is missing; run "
                        + "database/migrations/001_requested_account_indexes.sql");

        String definition = definitions.get(0);
        assertTrue(definition.contains("(" + column + ")"), definition);
        assertTrue(definition.contains("WHERE (" + predicate + ")"),
                definition);
    }
}
