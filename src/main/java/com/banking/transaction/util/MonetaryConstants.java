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

    public static final BigDecimal MAX_ACCOUNT_BALANCE =
            new BigDecimal("99999999999999999.99");

    private MonetaryConstants() {
    }
}