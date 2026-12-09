package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Small helpers so every part of the app rounds money the same way.
 *
 * <p>Money is always a {@link BigDecimal}, never a double: doubles cannot represent values like
 * 0.10 exactly, and tiny errors would pile up over a month of entries.
 */
public final class Money {

    /** Baht have two decimals (satang), so amounts shown to the user use two decimals. */
    public static final int DISPLAY_SCALE = 2;

    private Money() {}

    /** Rounds to two decimals, halves rounded up (0.125 becomes 0.13). */
    public static BigDecimal round(BigDecimal amount) {
        return amount.setScale(DISPLAY_SCALE, RoundingMode.HALF_UP);
    }
}
