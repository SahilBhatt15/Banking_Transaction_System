package com.banking.transaction.service;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the exact query blocks of database/reports.sql against data
 * created through the real processing service, and checks every
 * figure against hand-calculated expectations.
 *
 * <p>Reports that aggregate over the whole table are checked by the
 * difference between before and after this test's data, so they do
 * not depend on the table being empty.
 */
class ReportQueriesIntegrationTest extends ProcessingIntegrationTestSupport {

    private static final Path REPORTS_FILE = Path.of("database", "reports.sql");

    private static final Pattern REPORT_BLOCK = Pattern.compile(
            "-- @report (\\w+)\\R(.*?)-- @end", Pattern.DOTALL);

    private NamedParameterJdbcTemplate named;

    private long otherCustomerId;
    private String a1;
    private String a2;
    private String a3;
    private String b1;

    private Map<String, Long> failuresBefore;
    private Map<String, Object[]> dailyBefore;

    @BeforeEach
    void createReportData() {

        named = new NamedParameterJdbcTemplate(jdbcTemplate);

        failuresBefore = failureCounts();
        dailyBefore = dailyTotalsForToday();

        otherCustomerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO customers (full_name, email)
                VALUES (?, ?)
                RETURNING customer_id
                """,
                Long.class, "Report Other Customer",
                "report-other-" + runId + "@test.com");

        a1 = createAccount("A1", "10000.00", "ACTIVE");
        a2 = createAccount("A2", "500.00", "ACTIVE");
        a3 = createAccount("A3", "100.00", "INACTIVE");
        b1 = "PRC-" + runId + "-B1";
        jdbcTemplate.update(
                """
                INSERT INTO accounts
                    (account_number, customer_id, balance, status)
                VALUES (?, ?, 1000.00, 'ACTIVE')
                """,
                b1, otherCustomerId);

        expect(TransactionStatus.SUCCESS,
                processingService.process(deposit("D1", a1, "1000.00")));
        expect(TransactionStatus.SUCCESS,
                processingService.process(withdrawal("W1", a1, "200.00")));
        expect(TransactionStatus.SUCCESS,
                processingService.process(transfer("T1", a1, a2, "300.00")));
        expect(TransactionStatus.SUCCESS,
                processingService.process(transfer("T2", a1, b1, "400.00")));
        expect(TransactionStatus.SUCCESS,
                processingService.process(transfer("T3", b1, a2, "50.00")));
        expect(TransactionStatus.FAILED,
                processingService.process(withdrawal("W2", a2, "99999.00")));
        expect(TransactionStatus.FAILED,
                processingService.process(deposit("D2", a3, "10.00")));
        expect(TransactionStatus.REJECTED,
                processingService.processRequest(new TransactionRequest(
                        txId("R1"), "WITHDRAWAL", a1, null, "-5", "ATM")));
    }

    /**
     * Replaces the base cleanup so the second customer's account is
     * removed after the transactions that reference it.
     */
    @Override
    @AfterEach
    void deleteOwnedRows() {

        super.deleteOwnedRows();

        jdbcTemplate.update(
                "DELETE FROM accounts WHERE customer_id = ?", otherCustomerId);
        jdbcTemplate.update(
                "DELETE FROM customers WHERE customer_id = ?", otherCustomerId);
    }

    @Test
    void shouldContainAllReportsWithExplainSupport() throws IOException {

        String file = Files.readString(REPORTS_FILE, StandardCharsets.UTF_8);
        Matcher matcher = REPORT_BLOCK.matcher(file);

        List<String> names = matcher.results().map(m -> m.group(1)).toList();
        assertEquals(List.of("top_accounts_by_volume", "failures_by_reason",
                "daily_amount_by_type", "accounts_above_threshold",
                "customer_history", "amount_by_customer_account"), names);

        REPORT_BLOCK.matcher(file).results().forEach(m ->
                assertTrue(m.group(2).trim().startsWith(":explain_prefix"),
                        m.group(1) + " must start with :explain_prefix"));
    }

    @Test
    void topAccountsShouldRankBySuccessfulTransactionCount() {

        List<Map<String, Object>> rows =
                runReport("top_accounts_by_volume", Map.of());

        assertTrue(rows.size() <= 10);
        List<Map<String, Object>> mine = mine(rows);

        // A1: deposit 1000, withdrawal 200, transfers out 300 and 400.
        assertEquals(a1, mine.get(0).get("account_number"));
        assertRow(mine.get(0), 4, "1900.00");

        // A2: in 300 and in 50. B1: in 400 and out 50. Tie on count,
        // A2 total 350 < B1 total 450, so B1 ranks first.
        assertEquals(b1, mine.get(1).get("account_number"));
        assertRow(mine.get(1), 2, "450.00");
        assertEquals(a2, mine.get(2).get("account_number"));
        assertRow(mine.get(2), 2, "350.00");

        // A3 had only a FAILED deposit: no volume.
        assertEquals(3, mine.size());
    }

    @Test
    void failuresShouldBeGroupedByCategoryAndStatus() {

        Map<String, Long> after = failureCounts();

        assertEquals(1, delta(after, ErrorCategory.INSUFFICIENT_BALANCE,
                TransactionStatus.FAILED));
        assertEquals(1, delta(after, ErrorCategory.ACCOUNT_INACTIVE,
                TransactionStatus.FAILED));
        assertEquals(1, delta(after, ErrorCategory.INVALID_AMOUNT,
                TransactionStatus.REJECTED));

        long totalDelta = after.values().stream().mapToLong(Long::longValue)
                .sum() - failuresBefore.values().stream()
                .mapToLong(Long::longValue).sum();
        assertEquals(3, totalDelta);

        List<Map<String, Object>> rows =
                runReport("failures_by_reason", Map.of());
        BigDecimal percentTotal = rows.stream()
                .map(r -> (BigDecimal) r.get("percent_of_failures"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(100.0, percentTotal.doubleValue(), 0.05);
    }

    @Test
    void dailyAmountsShouldIncludeOnlySuccessfulTransactions() {

        Map<String, Object[]> after = dailyTotalsForToday();

        assertDailyDelta(after, "DEPOSIT", 1, "1000.00");
        assertDailyDelta(after, "WITHDRAWAL", 1, "200.00");
        assertDailyDelta(after, "TRANSFER", 3, "750.00");
    }

    @Test
    void dailyAmountsShouldRespectExplicitDateRange() {

        List<Map<String, Object>> rows = runReport("daily_amount_by_type",
                Map.of("from_date", "2000-01-01", "to_date", "2000-01-31"));

        assertTrue(rows.isEmpty());
    }

    @Test
    void thresholdShouldMeanStrictlyMoreThanN() {

        List<Map<String, Object>> overOne = mine(runReport(
                "accounts_above_threshold", Map.of("min_transactions", 1)));
        // Ordered by count, then account number (A2 sorts before B1).
        assertEquals(List.of(a1, a2, b1), accountNumbers(overOne));

        Map<String, Object> first = overOne.get(0);
        assertEquals(4L, ((Number) first.get("transaction_count")).longValue());
        assertEquals(3L, ((Number) first.get("debit_count")).longValue());
        assertEquals(1L, ((Number) first.get("credit_count")).longValue());

        List<Map<String, Object>> overTwo = mine(runReport(
                "accounts_above_threshold", Map.of("min_transactions", 2)));
        assertEquals(List.of(a1), accountNumbers(overTwo));

        assertTrue(mine(runReport("accounts_above_threshold",
                Map.of("min_transactions", 4))).isEmpty(),
                "4 transactions is not more than 4");
    }

    @Test
    void customerHistoryShouldIncludeFailedAndRejectedAttempts() {

        List<Map<String, Object>> rows = runReport("customer_history",
                Map.of("customer_id", customerId));

        assertEquals(8, rows.size());

        assertHistory(rows.get(0), txId("D1"), "SUCCESS", "CREDIT", null);
        assertHistory(rows.get(1), txId("W1"), "SUCCESS", "DEBIT", null);
        assertHistory(rows.get(2), txId("T1"), "SUCCESS", "INTERNAL", null);
        assertHistory(rows.get(3), txId("T2"), "SUCCESS", "DEBIT", null);
        assertHistory(rows.get(4), txId("T3"), "SUCCESS", "CREDIT", null);
        assertHistory(rows.get(5), txId("W2"), "FAILED", "DEBIT",
                "INSUFFICIENT_BALANCE");
        assertHistory(rows.get(6), txId("D2"), "FAILED", "CREDIT",
                "ACCOUNT_INACTIVE");

        // Rejected rows store no transaction ID (ADR-020).
        assertHistory(rows.get(7), null, "REJECTED", "DEBIT",
                "INVALID_AMOUNT");
        assertEquals(a1, rows.get(7).get("source_account"));
        assertEquals("-5", rows.get(7).get("requested_amount"));

        // Failed rows have no account IDs; numbers come from the request.
        assertEquals(a2, rows.get(5).get("source_account"));
        assertEquals(b1, rows.get(3).get("destination_account"));
    }

    // ---------------------------------------------------------------
    // Optional filters (ADR-025). Empty filters are covered by every
    // test above, which must keep their results unchanged.

    @Test
    void topAccountsShouldFilterByTypeCustomerAndAccount() {

        // Transfers only: A1 out 300 + 400; B1 in 400, out 50;
        // A2 in 300 + 50.
        List<Map<String, Object>> transfers = mine(runReport(
                "top_accounts_by_volume", Map.of("filter_type", "TRANSFER")));
        assertEquals(List.of(a1, b1, a2), accountNumbers(transfers));
        assertRow(transfers.get(0), 2, "700.00");

        List<Map<String, Object>> other = runReport("top_accounts_by_volume",
                Map.of("filter_customer", String.valueOf(otherCustomerId)));
        assertEquals(List.of(b1), accountNumbers(other));

        List<Map<String, Object>> deposits = runReport("top_accounts_by_volume",
                Map.of("filter_type", "DEPOSIT", "filter_account", a1));
        assertEquals(List.of(a1), accountNumbers(deposits));
        assertRow(deposits.get(0), 1, "1000.00");
    }

    @Test
    void failuresShouldFilterByTypeCustomerAndAccount() {

        Map<String, Long> byAccount = counts(runReport("failures_by_reason",
                Map.of("filter_account", a2)));
        assertEquals(Map.of("INSUFFICIENT_BALANCE/FAILED", 1L), byAccount);

        // The REJECTED request kept its requested account number.
        Map<String, Long> byCustomer = counts(runReport("failures_by_reason",
                Map.of("filter_customer", String.valueOf(customerId))));
        assertEquals(Map.of(
                "INSUFFICIENT_BALANCE/FAILED", 1L,
                "ACCOUNT_INACTIVE/FAILED", 1L,
                "INVALID_AMOUNT/REJECTED", 1L), byCustomer);

        Map<String, Long> deposits = counts(runReport("failures_by_reason",
                Map.of("filter_type", "DEPOSIT",
                        "filter_customer", String.valueOf(customerId))));
        assertEquals(Map.of("ACCOUNT_INACTIVE/FAILED", 1L), deposits);

        assertTrue(runReport("failures_by_reason",
                Map.of("filter_customer", String.valueOf(otherCustomerId)))
                .isEmpty(), "The other customer had no failures");
    }

    @Test
    void dailyAmountsShouldFilterByAccountAndCustomer() {

        List<Map<String, Object>> b1Rows = runReport("daily_amount_by_type",
                Map.of("filter_account", b1));
        assertEquals(1, b1Rows.size());
        assertEquals("TRANSFER", b1Rows.get(0).get("transaction_type"));
        assertEquals(2L, ((Number) b1Rows.get(0).get("transaction_count"))
                .longValue());
        assertEquals(0, new BigDecimal("450.00")
                .compareTo((BigDecimal) b1Rows.get(0).get("total_amount")));

        List<Map<String, Object>> withdrawals = runReport(
                "daily_amount_by_type",
                Map.of("filter_type", "WITHDRAWAL",
                        "filter_customer", String.valueOf(customerId)));
        assertEquals(1, withdrawals.size());
        assertEquals(0, new BigDecimal("200.00")
                .compareTo((BigDecimal) withdrawals.get(0).get("total_amount")));
    }

    @Test
    void thresholdShouldFilterByTypeAndCustomer() {

        // Transfers only: A1, A2 and B1 each have 2 legs.
        assertEquals(List.of(a1, a2, b1), accountNumbers(mine(runReport(
                "accounts_above_threshold",
                Map.of("min_transactions", 1, "filter_type", "TRANSFER")))));

        assertEquals(List.of(b1), accountNumbers(runReport(
                "accounts_above_threshold",
                Map.of("min_transactions", 1,
                        "filter_customer", String.valueOf(otherCustomerId)))));
    }

    @Test
    void customerHistoryShouldFilterByTypeAndAccount() {

        List<Map<String, Object>> transfers = runReport("customer_history",
                Map.of("customer_id", customerId, "filter_type", "TRANSFER"));
        assertEquals(3, transfers.size());
        assertHistory(transfers.get(0), txId("T1"), "SUCCESS", "INTERNAL", null);

        // Narrowed to A1, the internal transfer T1 is a DEBIT of A1.
        List<Map<String, Object>> a1Transfers = runReport("customer_history",
                Map.of("customer_id", customerId, "filter_type", "TRANSFER",
                        "filter_account", a1));
        assertEquals(2, a1Transfers.size());
        assertHistory(a1Transfers.get(0), txId("T1"), "SUCCESS", "DEBIT", null);
        assertHistory(a1Transfers.get(1), txId("T2"), "SUCCESS", "DEBIT", null);

        List<Map<String, Object>> a3Rows = runReport("customer_history",
                Map.of("customer_id", customerId, "filter_account", a3));
        assertEquals(1, a3Rows.size());
        assertHistory(a3Rows.get(0), txId("D2"), "FAILED", "CREDIT",
                "ACCOUNT_INACTIVE");
    }

    @Test
    void amountSummaryShouldGroupByAccountAndTypeWithSubtotals() {

        List<Map<String, Object>> rows = runReport(
                "amount_by_customer_account",
                Map.of("filter_customer", String.valueOf(customerId)));

        // A1: deposit 1000 in, withdrawal 200 out, transfers 300 + 400
        // out. A2: transfers 300 + 50 in. A3: only a FAILED deposit.
        assertEquals(6, rows.size(), rows.toString());
        assertSummary(rows.get(0), "DETAIL", a1, "DEPOSIT", 1, "0.00", "1000.00", "1000.00");
        assertSummary(rows.get(1), "DETAIL", a1, "TRANSFER", 2, "700.00", "0.00", "-700.00");
        assertSummary(rows.get(2), "DETAIL", a1, "WITHDRAWAL", 1, "200.00", "0.00", "-200.00");
        assertSummary(rows.get(3), "DETAIL", a2, "TRANSFER", 2, "0.00", "350.00", "350.00");
        assertSummary(rows.get(4), "CUSTOMER TOTAL", null, null, 6, "900.00", "1350.00", "450.00");
        assertSummary(rows.get(5), "GRAND TOTAL", null, null, 6, "900.00", "1350.00", "450.00");
        assertEquals(customerId,
                ((Number) rows.get(4).get("customer_id")).longValue());
        assertNull(rows.get(5).get("customer_id"));
    }

    @Test
    void amountSummaryShouldFilterByAccountAndType() {

        List<Map<String, Object>> rows = runReport(
                "amount_by_customer_account",
                Map.of("filter_account", b1, "filter_type", "TRANSFER"));

        // B1: in 400 from A1, out 50 to A2.
        assertEquals(3, rows.size(), rows.toString());
        assertSummary(rows.get(0), "DETAIL", b1, "TRANSFER", 2, "50.00", "400.00", "350.00");
        assertSummary(rows.get(1), "CUSTOMER TOTAL", null, null, 2, "50.00", "400.00", "350.00");
        assertEquals(otherCustomerId,
                ((Number) rows.get(1).get("customer_id")).longValue());
    }

    private static void assertSummary(Map<String, Object> row, String rowType,
                                      String account, String type, long count,
                                      String debit, String credit, String net) {
        assertEquals(rowType, row.get("row_type"), row.toString());
        assertEquals(account, row.get("account_number"), row.toString());
        assertEquals(type, row.get("transaction_type"), row.toString());
        assertEquals(count, ((Number) row.get("transaction_count")).longValue());
        assertEquals(0, new BigDecimal(debit).compareTo((BigDecimal) row.get("debit_amount")), row.toString());
        assertEquals(0, new BigDecimal(credit).compareTo((BigDecimal) row.get("credit_amount")), row.toString());
        assertEquals(0, new BigDecimal(net).compareTo((BigDecimal) row.get("net_amount")), row.toString());
    }

    private static Map<String, Long> counts(List<Map<String, Object>> rows) {
        Map<String, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            result.put(row.get("error_category") + "/"
                            + row.get("transaction_status"),
                    ((Number) row.get("failure_count")).longValue());
        }
        return result;
    }

    @Test
    void customerHistoryShouldShowOtherCustomerSideOnly() {

        List<Map<String, Object>> rows = runReport("customer_history",
                Map.of("customer_id", otherCustomerId));

        assertEquals(2, rows.size());
        assertHistory(rows.get(0), txId("T2"), "SUCCESS", "CREDIT", null);
        assertHistory(rows.get(1), txId("T3"), "SUCCESS", "DEBIT", null);
    }

    // ---------------------------------------------------------------

    private List<Map<String, Object>> runReport(String name,
                                                Map<String, ?> params) {

        Map<String, Object> all = new HashMap<>();
        all.put("min_transactions", 100);
        all.put("customer_id", 0L);
        all.put("from_date", "");
        all.put("to_date", "");
        all.put("filter_type", "");
        all.put("filter_customer", "");
        all.put("filter_account", "");
        all.putAll(params);

        return named.queryForList(reportSql(name), all);
    }

    /**
     * Extracts a report block and converts psql variables to named
     * parameters: :explain_prefix is removed, :'name' becomes :name.
     */
    private static String reportSql(String name) {

        try {
            String file = Files.readString(REPORTS_FILE, StandardCharsets.UTF_8);
            Matcher matcher = REPORT_BLOCK.matcher(file);
            while (matcher.find()) {
                if (matcher.group(1).equals(name)) {
                    String sql = matcher.group(2)
                            .replace(":explain_prefix", "")
                            .replaceAll(":'(\\w+)'", ":$1")
                            .trim();
                    return sql.endsWith(";")
                            ? sql.substring(0, sql.length() - 1) : sql;
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
        throw new IllegalArgumentException("No report block: " + name);
    }

    private Map<String, Long> failureCounts() {

        Map<String, Long> counts = new HashMap<>();
        for (Map<String, Object> row : runReport("failures_by_reason",
                Map.of())) {
            counts.put(row.get("error_category") + "/"
                            + row.get("transaction_status"),
                    ((Number) row.get("failure_count")).longValue());
        }
        return counts;
    }

    private long delta(Map<String, Long> after, ErrorCategory category,
                       TransactionStatus status) {

        String key = category.name() + "/" + status.name();
        return after.getOrDefault(key, 0L)
                - failuresBefore.getOrDefault(key, 0L);
    }

    private Map<String, Object[]> dailyTotalsForToday() {

        Object today = jdbcTemplate.queryForObject(
                "SELECT CURRENT_DATE", java.sql.Date.class);

        Map<String, Object[]> totals = new HashMap<>();
        for (Map<String, Object> row : runReport("daily_amount_by_type",
                Map.of())) {
            if (today.equals(row.get("transaction_date"))) {
                totals.put((String) row.get("transaction_type"),
                        new Object[]{row.get("transaction_count"),
                                row.get("total_amount")});
            }
        }
        return totals;
    }

    private void assertDailyDelta(Map<String, Object[]> after, String type,
                                  long count, String amount) {

        Object[] before = dailyBefore.getOrDefault(type,
                new Object[]{0L, BigDecimal.ZERO});
        Object[] now = after.get(type);
        assertNotNull(now, "No row for " + type);

        assertEquals(count, ((Number) now[0]).longValue()
                - ((Number) before[0]).longValue(), type + " count");
        assertEquals(0, new BigDecimal(amount).compareTo(
                ((BigDecimal) now[1]).subtract((BigDecimal) before[1])),
                type + " amount");
    }

    private List<Map<String, Object>> mine(List<Map<String, Object>> rows) {
        String prefix = "PRC-" + runId + "-";
        return rows.stream()
                .filter(r -> ((String) r.get("account_number"))
                        .startsWith(prefix))
                .toList();
    }

    private static List<Object> accountNumbers(
            List<Map<String, Object>> rows) {
        return rows.stream().map(r -> r.get("account_number")).toList();
    }

    private static void assertRow(Map<String, Object> row, long count,
                                  String amount) {
        assertEquals(count,
                ((Number) row.get("transaction_count")).longValue());
        assertEquals(0, new BigDecimal(amount)
                .compareTo((BigDecimal) row.get("total_amount")));
    }

    private static void assertHistory(Map<String, Object> row,
                                      String transactionId, String status,
                                      String direction, String category) {
        assertEquals(transactionId, row.get("transaction_id"));
        assertEquals(status, row.get("status"));
        assertEquals(direction, row.get("direction"),
                "direction of " + transactionId);
        assertEquals(category, row.get("error_category"));
    }

    private static void expect(TransactionStatus status,
                               TransactionResult result) {
        assertEquals(status, result.getStatus(), result.toString());
    }
}
