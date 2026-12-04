package com.banking.transaction.util;

import java.math.BigDecimal;

public final class MonetaryConstants {

    public static final int MONEY_PRECISION = 19;

    public static final int MONEY_SCALE = 2;

    public static final BigDecimal ZERO =
            new BigDecimal("0.00");

    public static final BigDecimal MIN_TRANSACTION_AMOUNT =
            new BigDecimal("0.01");

    public static final BigDecimal MAX_TRANSACTION_AMOUNT =
            new BigDecimal("99999999999999999.99");

    /** Per-transaction limit for UPI payments, INR (ADR-027). */
    public static final BigDecimal UPI_TRANSACTION_LIMIT =
            new BigDecimal("100000.00");

    public static final BigDecimal MAX_ACCOUNT_BALANCE =
            new BigDecimal("99999999999999999.99");

    private MonetaryConstants() {
    }
}