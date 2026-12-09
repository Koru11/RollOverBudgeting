package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A stockpile or miscellaneous purchase taken off the remaining period budget rather than counted
 * as daily spending.
 *
 * <p>A period expense reduces the daily allowance only from its {@code date} forward through the
 * end of the period, leaving earlier days untouched. Expenses dated before the period's {@code
 * firstDay} (such as early shopping days in a pay cycle) apply across all budget days from {@code
 * firstDay} onward.
 */
public record PeriodExpense(LocalDate date, BigDecimal amount) {

    public PeriodExpense {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
    }
}
