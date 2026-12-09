package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * The plan for one budget period, all amounts in the base currency.
 *
 * <p>{@code firstDay} and {@code lastDay} are the days that receive a daily allowance. Days
 * before {@code firstDay} (for example the shopping days at the start of a pay cycle) are not
 * budget days; money spent then belongs in {@code periodExpenses}.
 *
 * @param income total money available, the sum of {@link LockedConversion#baseAmount()} values
 * @param fixedCosts rent, electricity and other bills
 * @param savingsGoal money set aside and not to be spent
 * @param periodExpenses stockpile and miscellaneous spending that is taken off the whole budget
 *     instead of counting as daily spending
 */
public record BudgetPeriod(
        LocalDate firstDay,
        LocalDate lastDay,
        BigDecimal income,
        BigDecimal fixedCosts,
        BigDecimal savingsGoal,
        BigDecimal periodExpenses) {

    public BudgetPeriod {
        Objects.requireNonNull(firstDay, "firstDay");
        Objects.requireNonNull(lastDay, "lastDay");
        if (lastDay.isBefore(firstDay)) {
            throw new IllegalArgumentException("lastDay must not be before firstDay");
        }
        requireNotNegative("income", income);
        requireNotNegative("fixedCosts", fixedCosts);
        requireNotNegative("savingsGoal", savingsGoal);
        requireNotNegative("periodExpenses", periodExpenses);
    }

    /** Number of budget days, counting both the first and the last day. Never hardcoded. */
    public int dayCount() {
        return (int) (ChronoUnit.DAYS.between(firstDay, lastDay) + 1);
    }

    /** What is left to spend on daily life once everything planned has been taken off. */
    public BigDecimal spendable() {
        return income.subtract(fixedCosts).subtract(savingsGoal).subtract(periodExpenses);
    }

    private static void requireNotNegative(String name, BigDecimal value) {
        Objects.requireNonNull(value, name);
        if (value.signum() < 0) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
    }
}
