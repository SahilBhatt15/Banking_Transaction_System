package com.banking.transaction.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogMaskingTest {

    @Test
    void shouldKeepOnlyLastFourCharacters() {
        assertEquals("****1001", LogMasking.maskAccount("ACC1001001"));
        assertEquals("****0276", LogMasking.maskAccount("BMK000276"));
    }

    @Test
    void shouldFullyMaskShortValues() {
        assertEquals("****", LogMasking.maskAccount("1234"));
        assertEquals("****", LogMasking.maskAccount("A1"));
    }

    @Test
    void shouldShowDashForMissingValues() {
        assertEquals("-", LogMasking.maskAccount(null));
        assertEquals("-", LogMasking.maskAccount(""));
        assertEquals("-", LogMasking.maskAccount("   "));
    }

    @Test
    void shouldIgnoreSurroundingWhitespace() {
        assertEquals("****1001", LogMasking.maskAccount("  ACC1001001 "));
    }

    @Test
    void shouldNeutralizeControlCharacters() {
        String masked = LogMasking.maskAccount("ACC10\n01X");

        assertFalse(masked.contains("\n"));
        assertEquals("****�01X", masked);
    }
}
