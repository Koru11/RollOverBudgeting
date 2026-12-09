package com.rolloverbudget.backend.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Hand-checkable scenarios for the rollover rules. The numbers are invented on purpose (never
 * commit real finances to a public repository) but follow the same structure as the spreadsheet
 * this app replaces.
 */
class RolloverEngineTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 1);

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    /** day(1) is the first budget day. */
    private static LocalDate day(int number) {
        return START.plusDays(number - 1L);
    }

    private static DailySpend spend(int dayNumber, String amount) {
        return new DailySpend(day(dayNumber), bd(amount));
    }

    /** 10000 - 3000 - 1000 - 1500 = 4500 spendable, over 5 days = 900 per day. */
    private static BudgetPeriod fiveDayPeriod() {
        return new BudgetPeriod(day(1), day(5), bd("10000"), bd("3000"), bd("1000"), bd("1500"));
    }

    private static List<BigDecimal> balances(PeriodResult result) {
        return result.days().stream().map(d -> Money.round(d.balance())).toList();
    }

    @Test
    void allowanceIsSpendableMoneyDividedByBudgetDays() {
        PeriodResult result = RolloverEngine.calculate(fiveDayPeriod(), List.of());

        assertThat(result.spendable()).isEqualByComparingTo("4500");
        assertThat(result.dailyAllowance()).isEqualByComparingTo("900");
        assertThat(result.days()).hasSize(5);
    }

    @Test
    void daysWithoutSpendingStillReceiveTheirAllowance() {
        PeriodResult result = RolloverEngine.calculate(fiveDayPeriod(), List.of());

        assertThat(balances(result))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(bd("900"), bd("1800"), bd("2700"), bd("3600"), bd("4500"));
    }

    @Test
    void unspentMoneyRollsForwardIntoTheNextDay() {
        List<DailySpend> spends =
                List.of(spend(1, "700"), spend(2, "1100"), spend(4, "1000"), spend(5, "200"));

        PeriodResult result = RolloverEngine.calculate(fiveDayPeriod(), spends);

        assertThat(balances(result))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(bd("200"), bd("0"), bd("900"), bd("800"), bd("1500"));
        assertThat(result.totalSpent()).isEqualByComparingTo("3000");
        assertThat(result.remaining()).isEqualByComparingTo("1500");
    }

    @Test
    void overspendingBecomesADeficitThatCarriesForward() {
        PeriodResult result = RolloverEngine.calculate(fiveDayPeriod(), List.of(spend(1, "2000")));

        assertThat(balances(result))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(bd("-1100"), bd("-200"), bd("700"), bd("1600"), bd("2500"));
    }

    @Test
    void creditsSuchAsRefundsIncreaseTheBalance() {
        PeriodResult result =
                RolloverEngine.calculate(fiveDayPeriod(), List.of(spend(1, "900"), spend(2, "-300")));

        assertThat(balances(result).get(1)).isEqualByComparingTo("1200");
        assertThat(result.totalSpent()).isEqualByComparingTo("600");
    }

    @Test
    void severalEntriesOnTheSameDayAreAddedTogether() {
        PeriodResult result =
                RolloverEngine.calculate(fiveDayPeriod(), List.of(spend(1, "300"), spend(1, "400")));

        DayResult first = result.days().get(0);
        assertThat(first.spent()).isEqualByComparingTo("700");
        assertThat(first.balance()).isEqualByComparingTo("200");
    }

    @Test
    void periodExpensesLowerTheAllowanceForEveryDay() {
        BudgetPeriod withoutStockpile =
                new BudgetPeriod(day(1), day(5), bd("10000"), bd("3000"), bd("1000"), bd("0"));

        assertThat(RolloverEngine.calculate(withoutStockpile, List.of()).dailyAllowance())
                .isEqualByComparingTo("1200");
        assertThat(RolloverEngine.calculate(fiveDayPeriod(), List.of()).dailyAllowance())
                .isEqualByComparingTo("900");
    }

    @Test
    void midPeriodExpenseLowersAllowanceOnlyFromThatDayForward() {
        // 10000 - 3000 - 1000 = 6000 over 5 days -> 1200/day initially.
        // Adding a 900 period expense on day 3 (3 days remaining: days 3, 4, 5) cuts 300/day
        // from day 3 onward, leaving days 1 and 2 untouched.
        BudgetPeriod period =
                new BudgetPeriod(
                        day(1),
                        day(5),
                        bd("10000"),
                        bd("3000"),
                        bd("1000"),
                        List.of(new PeriodExpense(day(3), bd("900"))));

        PeriodResult result = RolloverEngine.calculate(period, List.of(spend(1, "200")));

        assertThat(result.days().get(0).allowance()).isEqualByComparingTo("1200");
        assertThat(result.days().get(1).allowance()).isEqualByComparingTo("1200");
        assertThat(result.days().get(2).allowance()).isEqualByComparingTo("900");
        assertThat(result.days().get(3).allowance()).isEqualByComparingTo("900");
        assertThat(result.days().get(4).allowance()).isEqualByComparingTo("900");
        assertThat(result.dailyAllowance()).isEqualByComparingTo("900");
        assertThat(balances(result))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(bd("1000"), bd("2200"), bd("3100"), bd("4000"), bd("4900"));
        assertThat(result.spendable()).isEqualByComparingTo("5100");
        assertThat(result.remaining()).isEqualByComparingTo("4900");
    }

    @Test
    void periodExpenseBeforeFirstDayAppliesToAllBudgetDays() {
        // Early shopping 2 days before firstDay reduces every budget day equally.
        BudgetPeriod period =
                new BudgetPeriod(
                        day(1),
                        day(5),
                        bd("10000"),
                        bd("3000"),
                        bd("1000"),
                        List.of(new PeriodExpense(day(1).minusDays(2), bd("1500"))));

        PeriodResult result = RolloverEngine.calculate(period, List.of());

        assertThat(result.days())
                .allSatisfy(d -> assertThat(d.allowance()).isEqualByComparingTo("900"));
        assertThat(balances(result))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(bd("900"), bd("1800"), bd("2700"), bd("3600"), bd("4500"));
    }

    @Test
    void multiplePeriodExpensesOnDifferentDatesStackFromEachDateForward() {
        // 6000 over 5 days = 1200/day.
        // Day 1: 500 over 5 days -> -100/day (allowance 1100 on days 1..5).
        // Day 4: 400 over 2 days -> -200/day (allowance 900 on days 4..5).
        BudgetPeriod period =
                new BudgetPeriod(
                        day(1),
                        day(5),
                        bd("10000"),
                        bd("3000"),
                        bd("1000"),
                        List.of(
                                new PeriodExpense(day(1), bd("500")),
                                new PeriodExpense(day(4), bd("400"))));

        PeriodResult result = RolloverEngine.calculate(period, List.of());

        List<BigDecimal> allowances =
                result.days().stream().map(d -> Money.round(d.allowance())).toList();
        assertThat(allowances)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(bd("1100"), bd("1100"), bd("1100"), bd("900"), bd("900"));
        assertThat(Money.round(result.days().get(4).balance())).isEqualByComparingTo("5100");
        assertThat(result.remaining()).isEqualByComparingTo("5100");
    }

    @Test
    void periodExpenseAfterLastDayOrNegativeAmountIsRejected() {
        assertThatThrownBy(
                        () ->
                                new BudgetPeriod(
                                        day(1),
                                        day(5),
                                        bd("1000"),
                                        bd("0"),
                                        bd("0"),
                                        List.of(new PeriodExpense(day(6), bd("100")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("after lastDay");

        assertThatThrownBy(() -> new PeriodExpense(day(1), bd("-10")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("amount");
    }

    @Test
    void allowanceThatDoesNotDivideEvenlyStillEndsOnTheRemainingBudget() {
        BudgetPeriod sevenDays =
                new BudgetPeriod(day(1), day(7), bd("1000"), bd("0"), bd("0"), bd("0"));

        PeriodResult result =
                RolloverEngine.calculate(sevenDays, List.of(spend(2, "100.50"), spend(5, "33.33")));

        assertThat(Money.round(result.dailyAllowance())).isEqualByComparingTo("142.86");
        assertThat(result.remaining()).isEqualByComparingTo("866.17");
        DayResult last = result.days().get(6);
        assertThat(Money.round(last.balance())).isEqualByComparingTo("866.17");
    }

    @Test
    void aSingleDayPeriodGetsTheWholeSpendableAmount() {
        BudgetPeriod oneDay =
                new BudgetPeriod(day(1), day(1), bd("500"), bd("100"), bd("0"), bd("0"));

        PeriodResult result = RolloverEngine.calculate(oneDay, List.of(spend(1, "150")));

        assertThat(result.dailyAllowance()).isEqualByComparingTo("400");
        assertThat(result.days().get(0).balance()).isEqualByComparingTo("250");
    }

    @Test
    void plannedCostsAboveIncomeGiveANegativeAllowanceInsteadOfAnError() {
        BudgetPeriod overCommitted =
                new BudgetPeriod(day(1), day(5), bd("1000"), bd("3000"), bd("0"), bd("0"));

        PeriodResult result = RolloverEngine.calculate(overCommitted, List.of());

        assertThat(result.isOverCommitted()).isTrue();
        assertThat(result.dailyAllowance()).isEqualByComparingTo("-400");
    }

    @Test
    void dayCountIsWorkedOutFromDatesAcrossMonthBoundaries() {
        BudgetPeriod period =
                new BudgetPeriod(
                        LocalDate.of(2026, 10, 25),
                        LocalDate.of(2026, 11, 22),
                        bd("0"),
                        bd("0"),
                        bd("0"),
                        bd("0"));

        assertThat(period.dayCount()).isEqualTo(29);
    }

    @Test
    void balanceOnFindsADayInsideThePeriodAndNothingOutsideIt() {
        PeriodResult result = RolloverEngine.calculate(fiveDayPeriod(), List.of());

        assertThat(result.balanceOn(day(3))).isPresent();
        assertThat(result.balanceOn(day(6))).isEmpty();
    }

    @Test
    void spendingOutsideTheBudgetDaysIsRejected() {
        assertThatThrownBy(() -> RolloverEngine.calculate(fiveDayPeriod(), List.of(spend(6, "10"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("outside the budget days");
    }

    @Test
    void aPeriodCannotEndBeforeItStarts() {
        assertThatThrownBy(
                        () ->
                                new BudgetPeriod(
                                        day(5), day(1), bd("100"), bd("0"), bd("0"), bd("0")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void negativeAmountsInThePlanAreRejected() {
        assertThatThrownBy(
                        () ->
                                new BudgetPeriod(
                                        day(1), day(5), bd("100"), bd("-1"), bd("0"), bd("0")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fixedCosts");
    }

    @Test
    void roundingUsesHalfUpToTwoDecimals() {
        assertThat(Money.round(bd("0.125"))).isEqualByComparingTo("0.13");
        assertThat(Money.round(bd("2.5"))).isEqualByComparingTo("2.50");
    }
}
