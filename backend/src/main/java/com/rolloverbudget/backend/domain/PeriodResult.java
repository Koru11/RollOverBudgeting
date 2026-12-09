package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Everything the engine works out for a period.
 *
 * @param spendable money available for daily life across the whole period
 * @param dailyAllowance the daily allowance in effect by the end of the period (equals {@code
 *     spendable / dayCount} when all period expenses occur on or before {@code firstDay})
 * @param days one result per budget day, in date order
 * @param totalSpent all daily spending recorded in the period
 * @param remaining spendable minus totalSpent: what is left of the whole budget
 */
public record PeriodResult(
        BigDecimal spendable,
        BigDecimal dailyAllowance,
        List<DayResult> days,
        BigDecimal totalSpent,
        BigDecimal remaining) {

    public PeriodResult {
        days = List.copyOf(days);
    }

    /** True when planned costs already exceed income, so total spendable money is below zero. */
    public boolean isOverCommitted() {
        return spendable.signum() < 0;
    }

    public Optional<DayResult> balanceOn(LocalDate date) {
        return days.stream().filter(day -> day.date().equals(date)).findFirst();
    }
}
