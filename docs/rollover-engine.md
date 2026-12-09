# Rollover engine: rules and how they map to the spreadsheet

Code: `backend/src/main/java/com/rolloverbudget/backend/domain/`

| Spreadsheet | Code | Meaning |
|---|---|---|
| Money received, THB column, and the total | `LockedConversion.baseAmount`, `LockedConversion.totalBase` | Income in THB at the rate of the day it was converted |
| Fixed costs (rent, electricity actual) | `BudgetPeriod.fixedCosts` | Bills taken off first |
| Saving | `BudgetPeriod.savingsGoal` | Set aside, not spent |
| StockPile | `BudgetPeriod.periodExpenses`, `PeriodExpense` | Stockpile and misc spending taken off the remaining budget from that day forward |
| Initial Budget | `BudgetPeriod.spendable()` | Income - fixed - savings - total period expenses |
| Daily Budget (budget / 29) | `DayResult.allowance`, `PeriodResult.dailyAllowance` | Allowance per budget day (lowered only from each period expense's date forward) |
| "29" typed in formulas | `BudgetPeriod.dayCount()` | Derived from `firstDay` and `lastDay` |
| Roller Budget row | `DayResult.balance` | Yesterday's balance + today's allowance - today's spending |
| Left Over | `PeriodResult.remaining` | Spendable minus all daily spending |
| Negative entries (refunds) | `DailySpend.amount < 0` | Credits increase the balance |

## Rules

```
initialSpendable = income - fixedCosts - savingsGoal
baseAllowance    = initialSpendable / dayCount
allowance(day)   = baseAllowance - sum(expense.amount / remainingDays(expense) for expenses on or before day)
balance(day)     = balance(previous day) + allowance(day) - spent(day)   first day starts from 0
remaining        = spendable - total daily spending
```

- Period expenses dated on or before `firstDay` (such as early stockpile shopping before the budget days begin) reduce all `dayCount` days equally, matching the spreadsheet.
- Period expenses dated mid-period reduce only that day and the remaining days after it, leaving past days untouched.

Money is `BigDecimal`. The engine keeps 10 decimals internally; use `Money.round` (2 decimals,
half up) only when showing values.
