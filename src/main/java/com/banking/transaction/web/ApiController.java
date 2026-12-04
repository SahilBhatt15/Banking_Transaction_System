package com.banking.transaction.web;

import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON API for the presentation UI (ADR-024).
 *
 * <p>Thin layer only: reads go to DashboardQueries and ReportQueries,
 * changes go to UiOperations, which calls the existing service layer.
 */
@RestController
@RequestMapping("/api")
@Profile("ui")
public class ApiController {

    /** A transaction as entered in the form; every field is raw text. */
    public record TransactionForm(String transactionId,
                                  String transactionType,
                                  String sourceAccountNumber,
                                  String destinationAccountNumber,
                                  String amount,
                                  String channel) {
    }

    /** Requests per run, and the worker counts to compare. */
    public record SimulationForm(Integer requests, List<Integer> workers) {
    }

    private final DashboardQueries queries;
    private final ReportQueries reports;
    private final UiOperations operations;
    private final TransactionTrace trace;

    public ApiController(DashboardQueries queries,
                         ReportQueries reports,
                         UiOperations operations,
                         TransactionTrace trace) {
        this.queries = queries;
        this.reports = reports;
        this.operations = operations;
        this.trace = trace;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return queries.summary();
    }

    @GetMapping("/accounts")
    public List<Map<String, Object>> accounts(
            @RequestParam(required = false) String prefix) {
        return queries.accounts(prefix);
    }

    @GetMapping("/transactions")
    public List<Map<String, Object>> transactions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String account) {
        return queries.transactions(status, account);
    }

    /**
     * Submits one transaction. Invalid input is not an HTTP error: the
     * service records it and returns status REJECTED, exactly as for
     * any other request source.
     */
    @PostMapping("/transactions")
    public TransactionResult submit(@RequestBody TransactionForm form) {
        return operations.submit(new TransactionRequest(
                trim(form.transactionId()),
                trim(form.transactionType()),
                trim(form.sourceAccountNumber()),
                trim(form.destinationAccountNumber()),
                trim(form.amount()),
                trim(form.channel())));
    }

    /**
     * Starts a simulation in the background. A run of 50,000 requests
     * with 1, 5, 10 and 20 workers takes minutes, so the browser polls
     * GET /api/demo/simulation for progress instead of waiting.
     */
    @PostMapping("/demo/simulation")
    public ResponseEntity<Map<String, Object>> startSimulation(
            @RequestBody SimulationForm form) {
        if (form.requests() == null || form.workers() == null) {
            throw new IllegalArgumentException(
                    "requests and workers are required");
        }
        return ResponseEntity.accepted().body(
                operations.startSimulation(form.requests(), form.workers()));
    }

    @GetMapping("/demo/simulation")
    public Map<String, Object> simulationStatus() {
        return operations.simulationStatus();
    }

    @PostMapping("/demo/concurrent-withdrawals")
    public Map<String, Object> concurrentWithdrawals() {
        return operations.concurrentWithdrawals();
    }

    @GetMapping("/reports")
    public List<Map<String, String>> reportList() {
        return ReportQueries.ORDER.stream()
                .map(name -> {
                    Map<String, String> entry = new LinkedHashMap<>();
                    entry.put("name", name);
                    entry.put("title", ReportQueries.TITLES.get(name));
                    return entry;
                })
                .toList();
    }

    @GetMapping("/reports/{name}")
    public List<Map<String, Object>> report(
            @PathVariable String name,
            @RequestParam Map<String, String> params) {
        return reports.run(name, params);
    }

    /** The execution plan of a report: EXPLAIN (ANALYZE, BUFFERS). */
    @GetMapping("/reports/{name}/plan")
    public List<String> reportPlan(
            @PathVariable String name,
            @RequestParam Map<String, String> params) {
        return reports.explain(name, params);
    }

    // ------------------------------------------------------------ admin

    /** Follows one transaction from the UI request to the database. */
    @GetMapping("/admin/trace")
    public Map<String, Object> trace(@RequestParam String transactionId) {
        return trace.trace(transactionId);
    }

    /** Freezes, unfreezes or deactivates an account. */
    @PostMapping("/admin/accounts/{accountNumber}/status")
    public Map<String, Object> accountStatus(
            @PathVariable String accountNumber,
            @RequestBody Map<String, String> body) {
        return operations.setAccountStatus(accountNumber, body.get("status"));
    }

    /** Sets a customer's KYC status to VERIFIED or PENDING. */
    @PostMapping("/admin/customers/{customerId}/kyc")
    public Map<String, Object> kycStatus(
            @PathVariable long customerId,
            @RequestBody Map<String, String> body) {
        return operations.setKycStatus(customerId, body.get("kycStatus"));
    }

    /** Empty form fields become null, as from any other request source. */
    private static String trim(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
