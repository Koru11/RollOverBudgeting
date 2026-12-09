package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Money spent on one day, in the base currency. A negative amount is a credit such as a refund,
 * which increases that day's balance.
 *
 * <p>Several entries on the same day are allowed; the engine adds them together.
 */
public record DailySpend(LocalDate date, BigDecimal amount) {

    public DailySpend {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(amount, "amount");
    }
}
