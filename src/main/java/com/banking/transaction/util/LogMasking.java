package com.banking.transaction.util;

/**
 * Masks account numbers for log output (assignment section 6.4: log the
 * relevant account identifier, but not full sensitive account data).
 *
 * <p>Only the last four characters are kept, which is enough to
 * correlate log lines with an account without exposing the full
 * number. The full value stays in the database for investigation.
 */
public final class LogMasking {

    static final int VISIBLE_CHARACTERS = 4;
    static final String MASK = "****";
    static final String ABSENT = "-";

    private LogMasking() {
    }

    /**
     * Returns "-" for a missing value, "****" for values of four
     * characters or fewer, otherwise "****" followed by the last four
     * characters. Control characters are replaced so that a log line
     * cannot be split or forged (log injection).
     */
    public static String maskAccount(String accountNumber) {

        if (accountNumber == null || accountNumber.isBlank()) {
            return ABSENT;
        }

        String value = accountNumber.strip()
                .replaceAll("\\p{Cntrl}", "�");

        if (value.length() <= VISIBLE_CHARACTERS) {
            return MASK;
        }

        return MASK + value.substring(value.length() - VISIBLE_CHARACTERS);
    }
}
