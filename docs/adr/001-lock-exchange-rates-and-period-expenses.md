# ADR 001: Lock exchange rates at conversion, and treat stockpile and misc spending as period expenses

Status: accepted (2026-11-29)

## Context

The owner earns in Myanmar Kyat (MMK) and lives on Thai Baht (THB). The MMK rate moves sharply
from day to day. Money that has already been converted must not appear to gain or lose value when
the rate moves afterwards. The Excel tracker this app replaces also separates "stockpile" and
miscellaneous purchases from normal daily spending and takes them off the whole budget.

## Decisions

1. **The budget is calculated in one base currency (THB).** The rollover engine never sees MMK.
2. **Each conversion is stored with the rate it actually happened at** (`LockedConversion`). It is
   immutable. The owner enters what was actually received; the rate is derived from it. Published
   rates from an API may be offered later as a suggestion, never as the source of truth.
3. **Income counts toward the budget at its locked THB value.** Rate changes after the conversion
   have no effect on any budget figure.
4. **Stockpile and miscellaneous spending are "period expenses".** They are subtracted from the
   whole period's spendable money before the daily allowance is calculated, and are not part of
   daily spending.
5. **Budget days are explicit** (`firstDay` to `lastDay`) and the number of days is derived from
   the dates, not hardcoded. Days before `firstDay` (for example early shopping days in a pay
   cycle) are not budget days.
6. **A period expense lowers the allowance for every budget day**, including days already past,
   which matches the spreadsheet. A forward-looking alternative is listed below.

## Consequences

- The engine is simple, pure and easy to test; currency handling lives at the edges.
- Past balances can change when a period expense is added or edited. This is intentional for now.
- Unconverted foreign money is not part of the budget until it is converted.

## Alternatives considered

- **Revalue foreign money daily at the live rate.** Rejected: it makes the owner's real purchasing
  power appear to change, which is exactly what must not happen.
- **Period expenses only affect days from their date onward.** Not chosen for now. Revisit if
  retroactive changes feel confusing; it would change `RolloverEngine` only.
- **A wallet that tracks unconverted MMK and converts lot by lot.** A good later feature
  (a portfolio showpiece), but not needed for the first version.
