package com.rolloverbudget.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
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
 * initialSpendable = income - fixedCosts - savingsGoal
 * baseAllowance    = initialSpendable / number of budget days
 * allowance(day)   = baseAllowance - sum(expense.amount / remainingDays(expense) for expenses on or before day)
 * balance(day)     = balance(previous day) + allowance(day) - spent(day)     (first day starts at 0)
 * </pre>
 *
 * Unspent money rolls into tomorrow, and overspending becomes a deficit that also rolls forward. A
 * period expense (stockpile or misc) lowers the daily allowance only from its date forward, never
 * changing past days' allowances.
 */
public final class RolloverEngine {

    /** Extra precision is kept inside the engine; round with {@link Money#round} only to display. */
    private static final int INTERNAL_SCALE = 10;

    private RolloverEngine() {}

    public static PeriodResult calculate(BudgetPeriod period, List<DailySpend> spends) {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(spends, "spends");

        BigDecimal initialSpendable =
                period.income().subtract(period.fixedCosts()).subtract(period.savingsGoal());
        BigDecimal runningAllowance =
                initialSpendable.divide(
                        BigDecimal.valueOf(period.dayCount()), INTERNAL_SCALE, RoundingMode.HALF_UP);

        Map<LocalDate, BigDecimal> allowanceReductionByDay = allowanceReductionsByDay(period);
        Map<LocalDate, BigDecimal> spentByDay = totalPerDay(period, spends);

        List<DayResult> days = new ArrayList<>(period.dayCount());
        BigDecimal balance = BigDecimal.ZERO;
        BigDecimal totalSpent = BigDecimal.ZERO;

        for (LocalDate date = period.firstDay();
                !date.isAfter(period.lastDay());
                date = date.plusDays(1)) {
            BigDecimal reduction = allowanceReductionByDay.getOrDefault(date, BigDecimal.ZERO);
            runningAllowance = runningAllowance.subtract(reduction);
            BigDecimal spent = spentByDay.getOrDefault(date, BigDecimal.ZERO);
            balance = balance.add(runningAllowance).subtract(spent);
            totalSpent = totalSpent.add(spent);
            days.add(new DayResult(date, runningAllowance, spent, balance));
        }

        BigDecimal spendable = period.spendable();
        return new PeriodResult(
                spendable, runningAllowance, days, totalSpent, spendable.subtract(totalSpent));
    }

    private static Map<LocalDate, BigDecimal> allowanceReductionsByDay(BudgetPeriod period) {
        Map<LocalDate, BigDecimal> reductions = new HashMap<>();
        for (PeriodExpense expense : period.periodExpenses()) {
            LocalDate effectiveDate =
                    expense.date().isBefore(period.firstDay()) ? period.firstDay() : expense.date();
            long remainingDays = ChronoUnit.DAYS.between(effectiveDate, period.lastDay()) + 1;
            BigDecimal perDayReduction =
                    expense.amount()
                            .divide(
                                    BigDecimal.valueOf(remainingDays),
                                    INTERNAL_SCALE,
                                    RoundingMode.HALF_UP);
            reductions.merge(effectiveDate, perDayReduction, BigDecimal::add);
        }
        return reductions;
    }

    private static Map<LocalDate, BigDecimal> totalPerDay(
            BudgetPeriod period, List<DailySpend> spends) {
        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        for (DailySpend spend : spends) {
            if (spend.date().isBefore(period.firstDay()) || spend.date().isAfter(period.lastDay())) {
                throw new IllegalArgumentException(
                        "Spending on "
                                + spend.date()
                                + " is outside the budget days "
                                + period.firstDay()
                                + " to "
                                + period.lastDay()
                                + "; record it as a period expense instead");
            }
            totals.merge(spend.date(), spend.amount(), BigDecimal::add);
        }
        return totals;
    }
}
