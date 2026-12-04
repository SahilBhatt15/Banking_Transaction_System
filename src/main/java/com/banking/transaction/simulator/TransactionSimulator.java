package com.banking.transaction.simulator;

import com.banking.transaction.model.TransactionChannel;
import com.banking.transaction.model.TransactionRequest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Generates reproducible synthetic transaction requests.
 *
 * <p>Generation is pure and deterministic. It has no database access
 * and no shared state, and it uses a single java.util.Random created
 * from the configured seed. The same config, account list and ID
 * prefix always yield exactly the same requests in the same order.
 * This is what makes runs with 1, 5, 10 and 20 workers comparable
 * (ADR-017).
 */
public final class TransactionSimulator {

    // An explicit list, not TransactionChannel.values(): UPI was added
    // later (ADR-027). Keeping the original four channels keeps every
    // seeded workload, and so every benchmark, identical to earlier
    // runs.
    private static final TransactionChannel[] CHANNELS = {
            TransactionChannel.ATM,
            TransactionChannel.INTERNET_BANKING,
            TransactionChannel.MOBILE_BANKING,
            TransactionChannel.BRANCH
    };

    private enum InvalidVariant {
        NEGATIVE_AMOUNT,
        ZERO_AMOUNT,
        TOO_MANY_DECIMALS,
        NON_NUMERIC_AMOUNT,
        UNKNOWN_TYPE,
        UNKNOWN_CHANNEL,
        SAME_ACCOUNT_TRANSFER,
        MISSING_ACCOUNT,
        MISSING_TRANSACTION_ID
    }

    private static final InvalidVariant[] INVALID_VARIANTS =
            InvalidVariant.values();

    /**
     * @param config         workload parameters
     * @param accountNumbers existing account numbers (active or
     *                       inactive); at least two, for transfers
     * @param idPrefix       prefix for generated transaction IDs; use a
     *                       distinct prefix per run when the database
     *                       is not reset between runs
     */
    public SimulatedWorkload generate(WorkloadConfig config,
                                      List<String> accountNumbers,
                                      String idPrefix) {

        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(idPrefix, "idPrefix");
        if (accountNumbers == null || accountNumbers.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two account numbers are required");
        }

        Random random = new Random(config.seed());
        List<String> accounts = List.copyOf(accountNumbers);
        long minCents = config.minAmount().movePointRight(2)
                .longValueExact();
        long maxCents = config.maxAmount().movePointRight(2)
                .longValueExact();
        int totalWeight = config.depositWeight()
                + config.withdrawalWeight() + config.transferWeight();
        int idWidth = String.valueOf(config.requestCount()).length();

        List<TransactionRequest> requests =
                new ArrayList<>(config.requestCount());
        List<RequestKind> kinds = new ArrayList<>(config.requestCount());
        // Indexes of earlier requests that can be repeated (valid ones).
        List<Integer> repeatable = new ArrayList<>();

        for (int i = 0; i < config.requestCount(); i++) {

            String id = idPrefix + zeroPad(i, idWidth);
            double roll = random.nextDouble();

            if (roll < config.duplicateRate() && !repeatable.isEmpty()) {
                int original =
                        repeatable.get(random.nextInt(repeatable.size()));
                requests.add(requests.get(original));
                kinds.add(RequestKind.DUPLICATE);
                continue;
            }

            if (roll < config.duplicateRate() + config.invalidRate()) {
                requests.add(invalidRequest(random, id, accounts));
                kinds.add(RequestKind.INVALID);
                continue;
            }

            String amount = randomAmount(random, minCents, maxCents);
            String channel = CHANNELS[random.nextInt(CHANNELS.length)].name();
            boolean unknownAccount =
                    random.nextDouble() < config.unknownAccountRate();
            int typeRoll = random.nextInt(totalWeight);

            String first = unknownAccount
                    ? "SIM-NOACC-" + zeroPad(i, idWidth)
                    : pick(random, accounts);

            TransactionRequest request;
            RequestKind kind;

            if (typeRoll < config.depositWeight()) {
                request = new TransactionRequest(
                        id, "DEPOSIT", null, first, amount, channel);
                kind = RequestKind.DEPOSIT;

            } else if (typeRoll < config.depositWeight()
                    + config.withdrawalWeight()) {
                request = new TransactionRequest(
                        id, "WITHDRAWAL", first, null, amount, channel);
                kind = RequestKind.WITHDRAWAL;

            } else {
                String second = pickOther(random, accounts, first);
                request = new TransactionRequest(
                        id, "TRANSFER", first, second, amount, channel);
                kind = RequestKind.TRANSFER;
            }

            requests.add(request);
            kinds.add(unknownAccount ? RequestKind.UNKNOWN_ACCOUNT : kind);
            repeatable.add(i);
        }

        return new SimulatedWorkload(requests, kinds);
    }

    private static TransactionRequest invalidRequest(Random random,
                                                     String id,
                                                     List<String> accounts) {

        String a = pick(random, accounts);
        String b = pickOther(random, accounts, a);
        String channel = CHANNELS[random.nextInt(CHANNELS.length)].name();
        InvalidVariant variant =
                INVALID_VARIANTS[random.nextInt(INVALID_VARIANTS.length)];

        return switch (variant) {
            case NEGATIVE_AMOUNT -> new TransactionRequest(
                    id, "DEPOSIT", null, a, "-100.00", channel);
            case ZERO_AMOUNT -> new TransactionRequest(
                    id, "WITHDRAWAL", a, null, "0.00", channel);
            case TOO_MANY_DECIMALS -> new TransactionRequest(
                    id, "TRANSFER", a, b, "10.005", channel);
            case NON_NUMERIC_AMOUNT -> new TransactionRequest(
                    id, "DEPOSIT", null, a, "ten", channel);
            case UNKNOWN_TYPE -> new TransactionRequest(
                    id, "LOAN", null, a, "100.00", channel);
            case UNKNOWN_CHANNEL -> new TransactionRequest(
                    id, "DEPOSIT", null, a, "100.00", "FAX");
            case SAME_ACCOUNT_TRANSFER -> new TransactionRequest(
                    id, "TRANSFER", a, a, "100.00", channel);
            case MISSING_ACCOUNT -> new TransactionRequest(
                    id, "WITHDRAWAL", null, null, "100.00", channel);
            case MISSING_TRANSACTION_ID -> new TransactionRequest(
                    null, "DEPOSIT", null, a, "100.00", channel);
        };
    }

    private static String randomAmount(Random random,
                                       long minCents,
                                       long maxCents) {

        long cents = minCents + (long) (random.nextDouble()
                * (maxCents - minCents + 1));
        cents = Math.min(cents, maxCents);
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }

    private static String pick(Random random, List<String> accounts) {
        return accounts.get(random.nextInt(accounts.size()));
    }

    private static String pickOther(Random random,
                                    List<String> accounts,
                                    String exclude) {

        String candidate;
        do {
            candidate = pick(random, accounts);
        } while (candidate.equals(exclude));
        return candidate;
    }

    private static String zeroPad(int value, int width) {
        String text = Integer.toString(value);
        return "0".repeat(Math.max(0, width - text.length())) + text;
    }
}
