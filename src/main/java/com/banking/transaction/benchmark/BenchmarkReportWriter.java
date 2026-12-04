package com.banking.transaction.benchmark;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Formats benchmark results as a Markdown report. Formatting is pure
 * (no I/O) so that it can be unit-tested; writing is separate.
 */
public final class BenchmarkReportWriter {

    public String format(String timestamp,
                         Map<String, String> environment,
                         BenchmarkSettings settings,
                         List<BenchmarkResult> results) {

        StringBuilder md = new StringBuilder();

        md.append("# Benchmark Results\n\n");
        md.append("Generated: ").append(timestamp).append("\n\n");
        md.append("All figures below were measured by BenchmarkRunner. "
                + "None are estimated.\n\n");

        md.append("## Environment\n\n| Item | Value |\n|---|---|\n");
        environment.forEach((key, value) ->
                md.append("| ").append(key).append(" | ")
                        .append(value).append(" |\n"));

        md.append("\n## Workload\n\n| Setting | Value |\n|---|---|\n");
        row(md, "Seed", settings.seed());
        row(md, "Requests per run", settings.requests());
        row(md, "Mix", "30% deposit / 30% withdrawal / 40% transfer; "
                + "2% invalid, 2% duplicate, 1% unknown account");
        row(md, "Accounts", settings.accounts()
                + " (" + settings.inactiveAccounts() + " inactive)");
        row(md, "Initial balance per account", settings.initialBalance());
        row(md, "Queue capacity", settings.queueCapacity());
        row(md, "Warm-up requests (untimed)", settings.warmupRequests());

        md.append("\n## Results\n\n");
        md.append("| Workers | Time (s) | TPS | Success | Failed "
                + "| Rejected | Duplicates | Errors | Correct |\n");
        md.append("|---:|---:|---:|---:|---:|---:|---:|---:|:---:|\n");

        for (BenchmarkResult r : results) {
            md.append(String.format(Locale.ROOT,
                    "| %d | %.2f | %.1f | %d | %d | %d | %d | %d | %s |%n",
                    r.workers(), r.elapsedSeconds(),
                    r.transactionsPerSecond(), r.responseSuccess(),
                    r.responseFailed(), r.responseRejected(),
                    r.responseDuplicates(), r.executionErrors(),
                    r.correct() ? "yes" : "NO"));
        }

        md.append("\n## Correctness Checks\n\n");
        md.append("| Workers | Initial total | Final total "
                + "| Expected final | Negative balances "
                + "| PROCESSING rows |\n");
        md.append("|---:|---:|---:|---:|---:|---:|\n");

        for (BenchmarkResult r : results) {
            md.append(String.format(Locale.ROOT,
                    "| %d | %s | %s | %s | %d | %d |%n",
                    r.workers(), r.initialTotal().toPlainString(),
                    r.finalTotal().toPlainString(),
                    r.expectedFinalTotal().toPlainString(),
                    r.negativeBalances(), r.dbProcessing()));
        }

        md.append("\nExpected final total = initial total + successful "
                + "deposits - successful withdrawals. Transfers do not "
                + "change the total.\n\n");
        md.append("Success and failure counts can differ slightly between "
                + "runs. Concurrent execution order changes which "
                + "withdrawals and transfers find sufficient balance, and "
                + "whether a duplicate arrives while its original is "
                + "still in progress.\n");

        return md.toString().replace("\r\n", "\n");
    }

    public Path write(Path directory, String fileName, String content)
            throws IOException {

        Files.createDirectories(directory);
        Path file = directory.resolve(fileName);
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private static void row(StringBuilder md, String key, Object value) {
        md.append("| ").append(key).append(" | ")
                .append(value).append(" |\n");
    }
}
