package com.banking.transaction.benchmark;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BenchmarkReportWriterTest {

    private final BenchmarkReportWriter writer = new BenchmarkReportWriter();

    private static BenchmarkSettings settings() {
        return new BenchmarkSettings(42L, 1000, List.of(1, 5), 100, 50, 2,
                new BigDecimal("1000.00"), 0, 60);
    }

    private static BenchmarkResult result(int workers, long nanos,
                                          String finalTotal) {
        return new BenchmarkResult(workers, 1000, nanos,
                900, 80, 20, 15, 0,
                900, 80, 20, 0,
                new BigDecimal("50000.00"), new BigDecimal(finalTotal),
                new BigDecimal("50100.00"), 0);
    }

    @Test
    void shouldFormatResultsWithTpsAndCorrectness() {

        Map<String, String> env = new LinkedHashMap<>();
        env.put("Java", "21");

        String report = writer.format("2026-12-04T10:00:00+05:30", env,
                settings(), List.of(
                        result(1, 2_000_000_000L, "50100.00"),
                        result(5, 500_000_000L, "50099.00")));

        assertTrue(report.contains("| Java | 21 |"));
        assertTrue(report.contains("| Seed | 42 |"));
        // 1000 requests in 2 s = 500 TPS; in 0.5 s = 2000 TPS.
        assertTrue(report.contains("| 1 | 2.00 | 500.0 | 900 | 80 | 20 "
                + "| 15 | 0 | yes |"), report);
        assertTrue(report.contains("| 5 | 0.50 | 2000.0 |"));
        // The second result fails conservation and must say so.
        assertTrue(report.contains("| 0 | NO |"));
        assertFalse(report.contains("\r"));
    }

    @Test
    void shouldReportIncorrectRunWhenAnyCheckFails() {

        assertTrue(result(1, 1, "50100.00").correct());
        assertFalse(result(1, 1, "50099.99").correct());

        BenchmarkResult stuck = new BenchmarkResult(1, 1000, 1,
                900, 80, 20, 0, 0, 900, 80, 19, 1,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, 0);
        assertFalse(stuck.correct(), "PROCESSING rows must fail the run");

        BenchmarkResult missing = new BenchmarkResult(1, 1000, 1,
                900, 80, 10, 0, 0, 900, 80, 10, 0,
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, 0);
        assertFalse(missing.correct(), "Every request needs a response");
    }

    @Test
    void shouldWriteReportFile(@TempDir Path dir) throws Exception {

        Path file = writer.write(dir.resolve("out"), "r.md", "# hi\n");

        assertEquals("# hi\n", Files.readString(file));
    }

    @Test
    void shouldRejectInvalidSettings() {

        BigDecimal one = BigDecimal.ONE;
        assertThrows(IllegalArgumentException.class, () ->
                new BenchmarkSettings(1, 0, List.of(1), 1, 2, 0, one, 0, 1));
        assertThrows(IllegalArgumentException.class, () ->
                new BenchmarkSettings(1, 1, List.of(), 1, 2, 0, one, 0, 1));
        assertThrows(IllegalArgumentException.class, () ->
                new BenchmarkSettings(1, 1, List.of(0), 1, 2, 0, one, 0, 1));
    }
}
