# ADR 001: Lock exchange rates at conversion, and treat stockpile and misc spending as forward-only period expenses

Status: accepted (2026-11-29, amended 2026-12-09)

## Context

The owner earns in Myanmar Kyat (MMK) and lives on Thai Baht (THB). The MMK rate moves sharply
from day to day. Money that has already been converted must not appear to gain or lose value when
the rate moves afterwards. The Excel tracker this app replaces also separates "stockpile" and
miscellaneous purchases from normal daily spending and takes them off the budget rather than
counting them as a single day's overspend.

## Decisions

1. **The budget is calculated in one base currency (THB).** The rollover engine never sees MMK.
2. **Each conversion is stored with the rate it actually happened at** (`LockedConversion`). It is
   immutable. The owner enters what was actually received; the rate is derived from it. Published
   rates from an API may be offered later as a suggestion, never as the source of truth.
3. **Income counts toward the budget at its locked THB value.** Rate changes after the conversion
   have no effect on any budget figure.
4. **Stockpile and miscellaneous spending are "period expenses" (`PeriodExpense`).** They are not
   counted as daily spending.
5. **Budget days are explicit** (`firstDay` to `lastDay`) and the number of days is derived from
   the dates, not hardcoded. Days before `firstDay` (for example early shopping days in a pay
   cycle) are not budget days; expenses on those days apply across all budget days from `firstDay`
   onward.
6. **A period expense lowers the daily allowance only from its date forward** (by
   `amount / remainingDays` from `max(expense.date, firstDay)` through `lastDay`). Past days'
   allowances and balances are never rewritten when a new stockpile or misc purchase is recorded
   mid-period.

## Consequences

- The engine is simple, pure and easy to test; currency handling lives at the edges.
- Past daily history stays stable when a stockpile/misc purchase is logged later in the period,
  while upfront/early-cycle expenses still spread across the whole period just like the Excel sheet.
- Unconverted foreign money is not part of the budget until it is converted.

## Alternatives considered

- **Revalue foreign money daily at the live rate.** Rejected: it makes the owner's real purchasing
  power appear to change, which is exactly what must not happen.
- **Retroactively reduce all days (including past days) when a period expense is added.** Rejected:
  rewriting past allowances and balances after the fact is unintuitive when logging a mid-period
  stockpile purchase.
- **A wallet that tracks unconverted MMK and converts lot by lot.** A good later feature
  (a portfolio showpiece), but not needed for the first version.
