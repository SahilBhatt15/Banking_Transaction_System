package com.banking.transaction.web;

import com.banking.transaction.util.TransactionConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs the five mandatory reports, and the admin summary report
 * (ADR-029), for the UI (ADR-024).
 *
 * <p>The SQL is read from database/reports.sql, the same file that psql
 * runs and that ReportQueriesIntegrationTest verifies, so there is only
 * one copy of each query. The psql variables are converted to named
 * parameters: :explain_prefix is removed and :'name' becomes :name.
 * User input is only ever bound as a parameter, never concatenated.
 */
@Component
@Profile("ui")
public class ReportQueries {

    /** Report names in the order of reports.sql. */
    public static final List<String> ORDER;

    /** Display title of each report. */
    public static final Map<String, String> TITLES;

    static {
        Map<String, String> titles = new LinkedHashMap<>();
        titles.put("top_accounts_by_volume",
                "Top 10 accounts by transaction volume");
        titles.put("failures_by_reason",
                "Failed and rejected transactions by reason");
        titles.put("daily_amount_by_type",
                "Daily transaction amount by type");
        titles.put("accounts_above_threshold",
                "Accounts with more than N transactions");
        titles.put("customer_history",
                "Complete transaction history of a customer");
        titles.put("amount_by_customer_account",
                "Transaction amount by customer, account and type");
        TITLES = Map.copyOf(titles);
        ORDER = List.copyOf(titles.keySet());
    }

    private static final Pattern REPORT_BLOCK = Pattern.compile(
            "-- @report (\\w+)\\R(.*?)-- @end", Pattern.DOTALL);

    private final NamedParameterJdbcTemplate jdbc;
    private final Map<String, String> sqlByName;

    public ReportQueries(NamedParameterJdbcTemplate jdbc,
                         @Value("${ui.reports-file}") String reportsFile) {
        this.jdbc = jdbc;
        this.sqlByName = load(Path.of(reportsFile));
    }

    private static final Set<String> TRANSACTION_TYPES =
            Set.of("DEPOSIT", "WITHDRAWAL", "TRANSFER");

    /**
     * Runs one report.
     *
     * <p>Parameters (all optional except customer_id for
     * customer_history):
     * <ul>
     *   <li>min_transactions, from_date, to_date: as in reports.sql;</li>
     *   <li>transaction_type: DEPOSIT, WITHDRAWAL or TRANSFER;</li>
     *   <li>customer_id: the customer of Report 5, and a customer
     *       filter for Reports 1-4;</li>
     *   <li>account_number: only this account.</li>
     * </ul>
     *
     * @param params raw request parameters; each is validated
     * @throws IllegalArgumentException for an unknown report or an
     *                                  invalid parameter
     */
    public List<Map<String, Object>> run(String name,
                                         Map<String, String> params) {
        String sql = sqlFor(name);
        return jdbc.queryForList(sql, bind(name, params));
    }

    /**
     * The execution plan of one report, measured by running it:
     * EXPLAIN (ANALYZE, BUFFERS), the same prefix that reports.sql uses
     * with psql. The reports are read-only SELECT statements, so
     * running them for the plan changes no data.
     */
    public List<String> explain(String name, Map<String, String> params) {
        String sql = "EXPLAIN (ANALYZE, BUFFERS) " + sqlFor(name);
        return jdbc.queryForList(sql, bind(name, params), String.class);
    }

    private String sqlFor(String name) {
        String sql = sqlByName.get(name);
        if (sql == null) {
            throw new IllegalArgumentException("Unknown report");
        }
        return sql;
    }

    private static Map<String, Object> bind(String name,
                                            Map<String, String> params) {
        long customer = positiveLong(params.get("customer_id"), 0L,
                "customer_id");
        if ("customer_history".equals(name) && customer == 0L) {
            throw new IllegalArgumentException(
                    "Customer ID is required for this report");
        }
        Map<String, Object> bound = new HashMap<>();
        bound.put("min_transactions",
                positiveLong(params.get("min_transactions"), 100L,
                        "min_transactions"));
        bound.put("customer_id", customer);
        bound.put("from_date", date(params.get("from_date"), "from_date"));
        bound.put("to_date", date(params.get("to_date"), "to_date"));
        bound.put("filter_type", transactionType(params.get("transaction_type")));
        bound.put("filter_customer", customer == 0L ? "" : String.valueOf(customer));
        bound.put("filter_account", accountNumber(params.get("account_number")));
        return bound;
    }

    private static String transactionType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String type = value.strip().toUpperCase(Locale.ROOT);
        if (!TRANSACTION_TYPES.contains(type)) {
            throw new IllegalArgumentException(
                    "transaction_type must be DEPOSIT, WITHDRAWAL or TRANSFER");
        }
        return type;
    }

    private static String accountNumber(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String account = value.strip();
        if (account.length() > TransactionConstants.MAX_ACCOUNT_NUMBER_LENGTH
                || account.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("account_number is not valid");
        }
        return account;
    }

    static Map<String, String> load(Path file) {
        String text;
        try {
            text = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Cannot read reports file " + file.toAbsolutePath()
                            + "; start the UI from the project folder",
                    exception);
        }
        Map<String, String> result = new LinkedHashMap<>();
        Matcher matcher = REPORT_BLOCK.matcher(text);
        while (matcher.find()) {
            String sql = matcher.group(2)
                    .replace(":explain_prefix", "")
                    .replaceAll(":'(\\w+)'", ":$1")
                    .trim();
            if (sql.endsWith(";")) {
                sql = sql.substring(0, sql.length() - 1);
            }
            result.put(matcher.group(1), sql);
        }
        if (!result.keySet().containsAll(ORDER)) {
            throw new IllegalStateException(
                    "reports.sql is missing a report; expected " + ORDER
                            + ", found " + result.keySet());
        }
        return Map.copyOf(result);
    }

    private static long positiveLong(String value, long fallback,
                                     String name) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            long parsed = Long.parseLong(value.trim());
            if (parsed < 0) {
                throw new IllegalArgumentException(name
                        + " must not be negative");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(name + " must be a number");
        }
    }

    /** Empty string means "use the report's default range". */
    private static String date(String value, String name) {
        if (value == null || value.isBlank()) {
            return "";
        }
        try {
            return LocalDate.parse(value.trim()).toString();
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(name
                    + " must be a date (yyyy-mm-dd)");
        }
    }
}
