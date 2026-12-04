package com.banking.transaction.web;

import com.banking.transaction.model.ErrorCategory;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.model.TransactionResult;
import com.banking.transaction.model.TransactionStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web layer of the UI (ADR-024): request mapping, JSON format and error
 * handling. The service and database are mocked; no database is used.
 */
@WebMvcTest(ApiController.class)
@Import({ApiExceptionHandler.class, JsonConfig.class})
@ActiveProfiles("ui")
class ApiControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private DashboardQueries queries;

    @MockitoBean
    private ReportQueries reports;

    @MockitoBean
    private UiOperations operations;

    @Test
    void shouldPassTrimmedFieldsToServiceAndReturnResult() throws Exception {

        when(operations.submit(any())).thenReturn(new TransactionResult(
                "UI-1", TransactionStatus.FAILED,
                ErrorCategory.INSUFFICIENT_BALANCE,
                "Insufficient balance", 12, false));

        mvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"transactionId":" UI-1 ",
                                 "transactionType":"WITHDRAWAL",
                                 "sourceAccountNumber":" BMK000100 ",
                                 "destinationAccountNumber":"  ",
                                 "amount":"7000.00",
                                 "channel":"ATM"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCategory")
                        .value("INSUFFICIENT_BALANCE"))
                .andExpect(jsonPath("$.durationMs").value(12));

        ArgumentCaptor<TransactionRequest> captor =
                ArgumentCaptor.forClass(TransactionRequest.class);
        verify(operations).submit(captor.capture());
        TransactionRequest request = captor.getValue();
        assertEquals("UI-1", request.getTransactionId());
        assertEquals("BMK000100", request.getSourceAccountNumber());
        assertNull(request.getDestinationAccountNumber(),
                "A blank field must reach the validator as missing");
        assertEquals("7000.00", request.getAmount());
    }

    @Test
    void shouldSendMoneyAsExactDecimalString() throws Exception {

        when(queries.summary()).thenReturn(Map.of(
                "total_balance", new BigDecimal("99205535.10")));

        mvc.perform(get("/api/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_balance").value("99205535.10"));
    }

    @Test
    void shouldAnswerConflictWhileAnotherOperationRuns() throws Exception {

        when(operations.concurrentWithdrawals())
                .thenThrow(new OperationBusyException());

        mvc.perform(post("/api/demo/concurrent-withdrawals"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error",
                        containsString("Another operation is running")));
    }

    @Test
    void shouldRejectInvalidInputWithBadRequest() throws Exception {

        when(queries.transactions("DONE", null))
                .thenThrow(new IllegalArgumentException("Unknown status"));

        mvc.perform(get("/api/transactions").param("status", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown status"));

        mvc.perform(post("/api/demo/simulation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requests\":100}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(operations);

        mvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Request body is not valid JSON"));
    }

    @Test
    void shouldHideInternalErrorDetails() throws Exception {

        when(queries.accounts(any())).thenThrow(new IllegalStateException(
                "connection to jdbc:postgresql://secret-host failed"));

        mvc.perform(get("/api/accounts"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(not(containsString("secret-host"))))
                .andExpect(jsonPath("$.error").value(
                        "Unexpected server error; see the application log"));
    }

    @Test
    void shouldStartSimulationInBackgroundAndReportProgress() throws Exception {

        when(operations.startSimulation(50_000, List.of(1, 5, 10, 20)))
                .thenReturn(Map.of("status", "RUNNING", "totalRuns", 4));
        when(operations.simulationStatus())
                .thenReturn(Map.of("status", "RUNNING", "completedRuns", 2));

        mvc.perform(post("/api/demo/simulation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requests\":50000,\"workers\":[1,5,10,20]}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.totalRuns").value(4));

        mvc.perform(get("/api/demo/simulation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedRuns").value(2));
    }

    @Test
    void shouldListTheFiveReportsInOrder() throws Exception {

        mvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].name").value("top_accounts_by_volume"))
                .andExpect(jsonPath("$[4].name").value("customer_history"));
    }

    @Test
    void shouldPassReportParameters() throws Exception {

        when(reports.run("customer_history", Map.of("customer_id", "42")))
                .thenReturn(List.of(Map.of("status", "SUCCESS")));

        mvc.perform(get("/api/reports/customer_history")
                        .param("customer_id", "42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("SUCCESS"));
    }
}
