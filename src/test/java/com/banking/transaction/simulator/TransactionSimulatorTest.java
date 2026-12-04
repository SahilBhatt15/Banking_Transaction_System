package com.banking.transaction.simulator;

import com.banking.transaction.exception.InvalidTransactionException;
import com.banking.transaction.model.TransactionRequest;
import com.banking.transaction.service.TransactionRequestValidator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the workload generator. No database is used. The real
 * validator checks that each request kind takes the intended path.
 */
class TransactionSimulatorTest {

    private static final List<String> ACCOUNTS = IntStream.range(0, 20)
            .mapToObj(i -> "SIMACC-" + i)
            .toList();

    private final TransactionSimulator simulator = new TransactionSimulator();
    private final TransactionRequestValidator validator =
            new TransactionRequestValidator();

    @Test
    void shouldBeReproducibleForTheSameSeed() {

        SimulatedWorkload first = simulator.generate(
                WorkloadConfig.defaults(42L, 5_000), ACCOUNTS, "RUN-");
        SimulatedWorkload second = simulator.generate(
                WorkloadConfig.defaults(42L, 5_000), ACCOUNTS, "RUN-");

        assertEquals(first.size(), second.size());
        for (int i = 0; i < first.size(); i++) {
            assertEquals(key(first.getRequests().get(i)),
                    key(second.getRequests().get(i)),
                    "Request " + i + " differs");
            assertEquals(first.kindOf(i), second.kindOf(i));
        }
    }

    @Test
    void shouldDifferForDifferentSeeds() {

        List<String> a = keys(simulator.generate(
                WorkloadConfig.defaults(1L, 1_000), ACCOUNTS, "RUN-"));
        List<String> b = keys(simulator.generate(
                WorkloadConfig.defaults(2L, 1_000), ACCOUNTS, "RUN-"));

        assertNotEquals(a, b);
    }

    @Test
    void shouldGenerateRequestedCountWithUniqueIdsExceptDuplicates() {

        SimulatedWorkload workload = simulator.generate(
                WorkloadConfig.defaults(7L, 50_000), ACCOUNTS, "RUN-");

        assertEquals(50_000, workload.size());

        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < workload.size(); i++) {
            String id = workload.getRequests().get(i).getTransactionId();
            if (id == null) {
                assertEquals(RequestKind.INVALID, workload.kindOf(i));
                continue;
            }
            boolean repeated = seen.merge(id, 1, Integer::sum) > 1;
            assertEquals(workload.kindOf(i) == RequestKind.DUPLICATE,
                    repeated,
                    "Only DUPLICATE requests may repeat an ID (index "
                            + i + ")");
        }
    }

    /**
     * Each kind must take its intended path through the real validator:
     * INVALID requests are rejected, and every other kind passes.
     */
    @Test
    void shouldMatchValidatorBehaviourForEveryRequestKind() {

        SimulatedWorkload workload = simulator.generate(
                WorkloadConfig.defaults(11L, 20_000), ACCOUNTS, "RUN-");

        for (int i = 0; i < workload.size(); i++) {
            TransactionRequest request = workload.getRequests().get(i);

            if (workload.kindOf(i) == RequestKind.INVALID) {
                assertThrows(InvalidTransactionException.class,
                        () -> validator.validate(request),
                        "INVALID request passed validation: "
                                + key(request));
            } else {
                assertDoesNotThrow(() -> validator.validate(request),
                        "Valid request failed validation: "
                                + key(request));
            }
        }
    }

    @Test
    void shouldApproximateConfiguredMix() {

        Map<RequestKind, Integer> counts = simulator.generate(
                WorkloadConfig.defaults(99L, 50_000), ACCOUNTS, "RUN-")
                .kindCounts();

        assertRate(counts.get(RequestKind.INVALID), 0.02, 0.005);
        assertRate(counts.get(RequestKind.DUPLICATE), 0.02, 0.005);

        int valid = counts.get(RequestKind.DEPOSIT)
                + counts.get(RequestKind.WITHDRAWAL)
                + counts.get(RequestKind.TRANSFER);

        // Of valid-account requests: 30 / 30 / 40 percent.
        assertEquals(0.30, counts.get(RequestKind.DEPOSIT) / (double) valid,
                0.02);
        assertEquals(0.30,
                counts.get(RequestKind.WITHDRAWAL) / (double) valid, 0.02);
        assertEquals(0.40, counts.get(RequestKind.TRANSFER) / (double) valid,
                0.02);
        assertTrue(counts.get(RequestKind.UNKNOWN_ACCOUNT) > 0);
    }

    @Test
    void shouldKeepAmountsWithinRangeWithTwoDecimals() {

        SimulatedWorkload workload = simulator.generate(
                WorkloadConfig.defaults(5L, 10_000), ACCOUNTS, "RUN-");

        for (int i = 0; i < workload.size(); i++) {
            RequestKind kind = workload.kindOf(i);
            if (kind == RequestKind.INVALID) {
                continue;
            }
            BigDecimal amount = new BigDecimal(
                    workload.getRequests().get(i).getAmount());
            assertEquals(2, amount.scale());
            assertTrue(amount.compareTo(new BigDecimal("1.00")) >= 0);
            assertTrue(amount.compareTo(new BigDecimal("5000.00")) <= 0);
        }
    }

    @Test
    void shouldGenerateOnlyDepositsWhenOtherWeightsAreZero() {

        WorkloadConfig depositsOnly = new WorkloadConfig(3L, 1_000,
                1, 0, 0, 0.0, 0.0, 0.0,
                new BigDecimal("1.00"), new BigDecimal("2.00"));

        Map<RequestKind, Integer> counts = simulator.generate(
                depositsOnly, ACCOUNTS, "RUN-").kindCounts();

        assertEquals(1_000, counts.get(RequestKind.DEPOSIT));
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        BigDecimal one = new BigDecimal("1.00");

        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadConfig(1L, 0, 1, 1, 1, 0, 0, 0, one, one));
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadConfig(1L, 10, 0, 0, 0, 0, 0, 0, one, one));
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadConfig(1L, 10, 1, 1, 1, 1.5, 0, 0, one, one));
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadConfig(1L, 10, 1, 1, 1, 0.6, 0.6, 0, one, one));
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadConfig(1L, 10, 1, 1, 1, 0, 0, 0,
                        new BigDecimal("5.00"), one));
        assertThrows(IllegalArgumentException.class, () ->
                new WorkloadConfig(1L, 10, 1, 1, 1, 0, 0, 0,
                        new BigDecimal("0.001"), one));
        assertThrows(IllegalArgumentException.class, () ->
                simulator.generate(WorkloadConfig.defaults(1L, 10),
                        List.of("ONLY-ONE"), "RUN-"));
    }

    private static void assertRate(int count, double expected,
                                   double tolerance) {
        assertEquals(expected, count / 50_000.0, tolerance);
    }

    private static List<String> keys(SimulatedWorkload workload) {
        return workload.getRequests().stream()
                .map(TransactionSimulatorTest::key).toList();
    }

    private static String key(TransactionRequest r) {
        return String.join("|",
                String.valueOf(r.getTransactionId()),
                String.valueOf(r.getTransactionType()),
                String.valueOf(r.getSourceAccountNumber()),
                String.valueOf(r.getDestinationAccountNumber()),
                String.valueOf(r.getAmount()),
                String.valueOf(r.getChannel()));
    }
}
