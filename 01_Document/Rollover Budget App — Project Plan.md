# Rollover Budget App — Project Plan

Planner document for a portfolio project. Maintained by Claude (planner/manager); implementation is done by the owner with Antigravity. Created Nov 19, 2026.

## 1. Vision

Replace the personal Excel daily-budget tracker with a multi-user web application that does rollover budgeting: every day you receive an allowance, unspent money carries forward, and overspending becomes a deficit that carries forward too. The app should match the spreadsheet's behaviour exactly, then improve on it.

Secondary goal: a Git portfolio that shows professional engineering practice end to end (API design, auth, database migrations, testing, CI/CD, containers, cloud deployment, documentation).

## 2. Decisions so far

| Topic | Decision |
| --- | --- |
| Backend | Java with Spring Boot |
| Frontend | React (TypeScript recommended) |
| Users | Multi-user, sign-up and login |
| Hosting | Free, small host first; migrate or integrate with GCP or AWS later (card currently declined on both) |
| Build tool | Antigravity builds; Claude plans, documents and tracks |

Open decisions are listed in section 11.

## 3. Requirements

### MVP (must work to call it a budgeting app)

- Register, log in, log out (JWT-based auth).
- Create a budget period with a custom start and end date (periods do not have to be calendar months).
- Record income (any currency), fixed costs, savings goal and stockpile purchases for a period.
- Record daily spending entries with description, amount, date and optional category.
- Rollover engine computes the daily allowance and the running balance per day.
- Period dashboard: today's balance, remaining budget, days left, daily table.

### v1 (portfolio polish)

- Categories and spending charts.
- Multi-currency with exchange rates from an external API (cached).
- Recurring items (for example a monthly phone package).
- Utility tracking from meter readings (electricity units, rate, estimated bill).
- Period close: carry leftover to the next period or move it to savings.
- Import from the existing Excel file and export to CSV.
- Credits: negative entries for refunds and repayments.

### Later

- Installable PWA, notifications when the daily balance goes negative, shared budgets for two people, receipt photo upload.

## 4. Rollover engine rules

This is the core domain logic and must be a pure, heavily unit-tested module.

Definitions for one period:

- `N` = number of days from start date to end date, inclusive. Never hardcoded.
- `income_total` = sum of all income converted to the base currency.
- `spendable` = `income_total` − fixed costs − savings goal − stockpile purchases.
- `daily_allowance` = `spendable` / `N`.

Daily balance:

- `balance(0) = 0`
- `balance(d) = daily_allowance + balance(d−1) − spend(d)`
- `spend(d)` is the sum of that day's entries. Credits are negative amounts and increase the balance.
- Stockpile entries are not part of `spend(d)`; they are deducted from `spendable` up front.

Period close:

- `leftover = balance(N)`. The user chooses to carry it into the next period as opening money, or move it to savings. A negative leftover carries as a deficit.

Utilities:

- `units_used = reading(d) − reading(previous)`; `estimated_bill = units_used × rate`. Fixed costs may reference the estimated or the actual bill.

Rules to test: negative balances carry forward, empty days still receive an allowance, editing a past entry recomputes all later days, periods of different lengths, rounding to two decimals with a documented rounding mode.

## 5. Architecture

- **React SPA** talks to a **Spring Boot REST API** over HTTPS.
- **PostgreSQL** is the database; **Flyway** manages migrations.
- Spring Security with JWT access tokens and refresh tokens; passwords hashed with BCrypt.
- Layers: controller, service, repository, with the rollover engine as a framework-free domain package.
- External integration: an exchange-rate API behind an interface, with a cache and a fallback to the last known rate.
- Everything runs in Docker; `docker-compose` starts API, database and frontend locally with one command.
- Observability: structured logs, Spring Actuator health endpoint, simple metrics.

Repository layout (monorepo): `/backend`, `/frontend`, `/docs` (this plan, ADRs, diagrams), `/.github/workflows`, `docker-compose.yml`, `README.md`.

## 6. Data model (first draft)

- **users**: id, email, password\_hash, display\_name, base\_currency, created\_at
- **periods**: id, user\_id, name, start\_date, end\_date, savings\_goal, status (open or closed), opening\_balance
- **income\_sources**: id, period\_id, label, amount, currency, rate\_used
- **fixed\_costs**: id, period\_id, label, estimated\_amount, actual\_amount
- **categories**: id, user\_id, name
- **entries**: id, period\_id, entry\_date, description, amount, currency, category\_id, kind (daily, stockpile)
- **recurring\_items**: id, user\_id, label, amount, interval, category\_id
- **meter\_readings**: id, period\_id, reading\_date, units
- **exchange\_rates**: base, quote, rate, fetched\_at

Indexes on `entries(period_id, entry_date)` and `periods(user_id, start_date)`. Every query is scoped by the authenticated user.

## 7. API outline

Versioned under `/api/v1`, documented with OpenAPI/Swagger.

- `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`
- `GET/POST /periods`, `GET/PUT/DELETE /periods/{id}`, `POST /periods/{id}/close`
- `GET /periods/{id}/summary` returns allowance and per-day balances from the engine
- `GET/POST /periods/{id}/entries`, `PUT/DELETE /entries/{id}`
- `GET/POST /periods/{id}/income`, `/fixed-costs`, `/meter-readings`
- `GET/POST /categories`, `GET/POST /recurring`
- `GET /rates?base=MMK&quote=THB`
- `POST /import/excel`, `GET /export/csv`

Errors follow one format (RFC 7807 problem details).

## 8. Testing, CI/CD and DevOps

- **Tests:** JUnit 5 unit tests for the engine; Spring integration tests with Testcontainers (real Postgres); React component tests (Vitest and Testing Library); a few end-to-end tests (Playwright).
- **CI (GitHub Actions) on every pull request:** build, lint and format check, unit and integration tests, coverage report, dependency vulnerability scan, Docker image build.
- **CD on merge to main:** build and push the container image to a registry, deploy to the staging host, run a smoke test against the health endpoint; production deploy from a tagged release.
- **Repo hygiene:** branch protection, conventional commits, pull request template, Dependabot, semantic version tags, CHANGELOG.
- **Secrets:** environment variables and GitHub Actions secrets only; nothing in the repo.

## 9. Hosting strategy

Phase 1 (free): frontend on a static host (Vercel, Netlify or Cloudflare Pages); backend as a Docker container on a free-tier container host (Render or Fly.io); managed Postgres on a free tier (Neon or Supabase). Free-tier limits change often, so check current terms before committing and expect cold starts.

Phase 2 (cloud): because the app is containerised and configured through environment variables, moving to GCP (Cloud Run and Cloud SQL) or AWS (ECS/App Runner and RDS) is a deployment change, not a rewrite. Add infrastructure as code (Terraform) and document the migration in an ADR. If a card is accepted later, that phase becomes a headline portfolio item.

## 10. Roadmap

| Milestone | Scope | Done when |
| --- | --- | --- |
| M0 Foundation | Monorepo, README, Docker compose, empty Spring Boot and React apps, first CI workflow | CI is green on an empty app |
| M1 Engine | Rollover engine as a pure module with full unit tests, validated against the Excel's November numbers | Engine reproduces the spreadsheet |
| M2 Data and API | Postgres, Flyway, periods and entries endpoints, OpenAPI docs | API tested with Testcontainers |
| M3 Auth | Register, login, refresh, per-user data isolation | Cross-user access tests pass |
| M4 Frontend MVP | Login, period setup, daily entry, dashboard | A full period can be tracked in the UI |
| M5 Deploy v1 | CD pipeline, staging on free hosting, health check, smoke test | Public demo URL works |
| M6 v1 features | Categories, charts, currencies and rates, recurring items, utilities, period close | Feature list in section 3 complete |
| M7 Import, polish | Excel import, CSV export, e2e tests, accessibility, screenshots | Demo-ready |
| M8 Cloud migration | Terraform, GCP or AWS deploy, monitoring | Runs on a major cloud |

## 11. Open questions

1. Base currency and the list of currencies to support first (the Excel mixes MMK and THB).
2. Whether the Excel's "stockpile" concept stays a separate entry kind or becomes a category.
3. Java version and build tool (suggestion: Java 21 LTS with Maven or Gradle) and React setup (suggestion: Vite with TypeScript).
4. Repository name and public or private visibility until polished.
5. Whether the demo should ship with sample data so recruiters can try it without signing up.

## 12. Working agreement with Antigravity

- One milestone at a time; each task is small, with acceptance criteria written here first.
- Claude supplies a task brief per milestone (context, requirements, files to touch, tests expected) that can be pasted into Antigravity.
- After each task, the owner reports what was built and any deviations; Claude updates the progress log and the plan.
- Architecture changes are recorded as short decision records in `/docs/adr`.

## 13. Progress log

| Date | Update |
| --- | --- |
| 2026-11-19 | Excel analysed; stack, user model and hosting direction decided; plan drafted. Next step: answer open questions, then start M0. |
