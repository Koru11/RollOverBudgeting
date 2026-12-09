# Rollover engine: rules and how they map to the spreadsheet

Code: `backend/src/main/java/com/rolloverbudget/backend/domain/`

| Spreadsheet | Code | Meaning |
|---|---|---|
| Money received, THB column, and the total | `LockedConversion.baseAmount`, `LockedConversion.totalBase` | Income in THB at the rate of the day it was converted |
| Fixed costs (rent, electricity actual) | `BudgetPeriod.fixedCosts` | Bills taken off first |
| Saving | `BudgetPeriod.savingsGoal` | Set aside, not spent |
| StockPile | `BudgetPeriod.periodExpenses` | Stockpile and misc spending taken off the whole budget |
| Initial Budget | `BudgetPeriod.spendable()` | Income - fixed - savings - period expenses |
| Daily Budget (budget / 29) | `PeriodResult.dailyAllowance` | Spendable divided by the number of budget days |
| "29" typed in formulas | `BudgetPeriod.dayCount()` | Derived from `firstDay` and `lastDay` |
| Roller Budget row | `DayResult.balance` | Yesterday's balance + allowance - today's spending |
| Left Over | `PeriodResult.remaining` | Spendable minus all daily spending |
| Negative entries (refunds) | `DailySpend.amount < 0` | Credits increase the balance |

## Rules

```
spendable      = income - fixedCosts - savingsGoal - periodExpenses
dailyAllowance = spendable / dayCount
balance(day)   = balance(previous day) + dailyAllowance - spent(day)     first day starts from 0
remaining      = spendable - total daily spending
```

Money is `BigDecimal`. The engine keeps 10 decimals internally; use `Money.round` (2 decimals,
half up) only when showing values.
