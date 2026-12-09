package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The rollover budgeting rules. Pure Java: no Spring, no database, no clock, no currency
 * conversion. It only receives amounts that are already in the base currency, which makes it easy
 * to test and impossible for exchange-rate changes to affect it.
 *
 * <p>Rules:
 *
 * <pre>
 * spendable      = income - fixedCosts - savingsGoal - periodExpenses
 * dailyAllowance = spendable / number of budget days
 * balance(day)   = balance(previous day) + dailyAllowance - spent(day)     (first day starts at 0)
 * </pre>
 *
 * Unspent money rolls into tomorrow, and overspending becomes a deficit that also rolls forward.
 */
public final class RolloverEngine {

    /** Extra precision is kept inside the engine; round with {@link Money#round} only to display. */
    private static final int INTERNAL_SCALE = 10;

    private RolloverEngine() {}

    public static PeriodResult calculate(BudgetPeriod period, List<DailySpend> spends) {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(spends, "spends");

        BigDecimal spendable = period.spendable();
        BigDecimal allowance =
                spendable.divide(
                        BigDecimal.valueOf(period.dayCount()), INTERNAL_SCALE, RoundingMode.HALF_UP);

        Map<LocalDate, BigDecimal> spentByDay = totalPerDay(period, spends);

        List<DayResult> days = new ArrayList<>(period.dayCount());
        BigDecimal balance = BigDecimal.ZERO;
        BigDecimal totalSpent = BigDecimal.ZERO;

        for (LocalDate date = period.firstDay();
                !date.isAfter(period.lastDay());
                date = date.plusDays(1)) {
            BigDecimal spent = spentByDay.getOrDefault(date, BigDecimal.ZERO);
            balance = balance.add(allowance).subtract(spent);
            totalSpent = totalSpent.add(spent);
            days.add(new DayResult(date, allowance, spent, balance));
        }

        return new PeriodResult(
                spendable, allowance, days, totalSpent, spendable.subtract(totalSpent));
    }

    private static Map<LocalDate, BigDecimal> totalPerDay(
            BudgetPeriod period, List<DailySpend> spends) {
        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        for (DailySpend spend : spends) {
            if (spend.date().isBefore(period.firstDay()) || spend.date().isAfter(period.lastDay())) {
                throw new IllegalArgumentException(
                        "Spending on " + spend.date() + " is outside the budget days "
                                + period.firstDay() + " to " + period.lastDay()
                                + "; record it as a period expense instead");
            }
            totals.merge(spend.date(), spend.amount(), BigDecimal::add);
        }
        return totals;
    }
}
