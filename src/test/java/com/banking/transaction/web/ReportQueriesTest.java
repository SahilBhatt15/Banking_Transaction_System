package com.banking.transaction.web;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Loading of database/reports.sql and validation of report parameters.
 * No database: the JDBC template is mocked.
 */
class ReportQueriesTest {

    private static final String REPORTS_FILE = "database/reports.sql";

    private final NamedParameterJdbcTemplate jdbc =
            mock(NamedParameterJdbcTemplate.class);
    private final ReportQueries reports = new ReportQueries(jdbc, REPORTS_FILE);

    @Test
    void shouldLoadAllFiveReportsWithoutPsqlSyntax() {

        Map<String, String> sql = ReportQueries.load(Path.of(REPORTS_FILE));

        assertEquals(ReportQueries.ORDER.size(), sql.size());
        for (String name : ReportQueries.ORDER) {
            String query = sql.get(name);
            assertNotNull(query, name);
            assertFalse(query.contains(":explain_prefix"), name);
            assertFalse(query.contains(":'"), name);
            assertFalse(query.contains("\\"), name + " contains a psql command");
            assertFalse(query.endsWith(";"), name);
        }
        assertTrue(sql.get("customer_history").contains(":customer_id"));
        assertTrue(sql.get("daily_amount_by_type").contains(":from_date"));
    }

    @Test
    void shouldBindValidatedParameters() {

        reports.run("accounts_above_threshold",
                Map.of("min_transactions", " 85 ", "from_date", "2026-12-01"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> captor =
                ArgumentCaptor.forClass(Map.class);
        verify(jdbc).queryForList(anyString(), captor.capture());
        assertEquals(85L, captor.getValue().get("min_transactions"));
        assertEquals("2026-12-01", captor.getValue().get("from_date"));
        assertEquals("", captor.getValue().get("to_date"),
                "An empty date selects the report's default range");
        assertEquals("", captor.getValue().get("filter_type"),
                "No filter unless one is given");
        assertEquals("", captor.getValue().get("filter_customer"));
        assertEquals("", captor.getValue().get("filter_account"));
    }

    @Test
    void shouldBindFilters() {

        reports.run("failures_by_reason", Map.of(
                "transaction_type", " transfer ",
                "customer_id", "42",
                "account_number", " BMK000100 "));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> captor =
                ArgumentCaptor.forClass(Map.class);
        verify(jdbc).queryForList(anyString(), captor.capture());
        assertEquals("TRANSFER", captor.getValue().get("filter_type"));
        assertEquals("42", captor.getValue().get("filter_customer"));
        assertEquals(42L, captor.getValue().get("customer_id"));
        assertEquals("BMK000100", captor.getValue().get("filter_account"));
    }

    @Test
    void shouldRejectUnknownReportAndInvalidParameters() {

        for (Map<String, String> params : List.of(
                Map.of("customer_id", "1; DROP TABLE accounts"),
                Map.of("customer_id", "1", "min_transactions", "-1"),
                Map.of("customer_id", "1", "from_date", "05/12/2026"),
                Map.of("customer_id", "1", "transaction_type", "LOAN"),
                Map.of("customer_id", "1", "account_number", "X".repeat(31)),
                Map.of("customer_id", "1", "account_number", "BMK\n1"),
                Map.<String, String>of())) {
            assertThrows(IllegalArgumentException.class,
                    () -> reports.run("customer_history", params),
                    params.toString());
        }
        assertThrows(IllegalArgumentException.class,
                () -> reports.run("drop_everything", Map.of()));
        verifyNoInteractions(jdbc);
    }
}
