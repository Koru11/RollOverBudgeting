# Task Brief 00: Environment Setup Guide

> Paste this whole file into Antigravity as the task. Your only deliverable is a new file,
> `docs/ENVIRONMENT_SETUP.md`. Do not install anything, create the project, or write
> application code in this task.

## 1. Context

I am building **Rollover Budget**, a multi-user web app that replaces my Excel daily-budget
tracker. Each day I get a spending allowance; unspent money carries forward and overspending
becomes a deficit that carries forward. The project is also a **portfolio piece**, so the
tooling must show professional practice: REST API, auth, migrations, tests, CI/CD, Docker,
cloud deployment.

Your job in this task: write the setup guide I will follow to prepare my machine and the
repository. I will install things myself, step by step, from your guide.

## 2. Technology decisions (already made)

| Layer | Choice |
|---|---|
| Language / runtime | Java, latest LTS (currently Java 25) |
| Backend framework | Spring Boot, latest stable 4.x release |
| Build tool | Maven (with the Maven Wrapper `mvnw` committed) |
| Database | PostgreSQL, current stable major, run in Docker locally |
| Migrations | Flyway |
| Auth | Spring Security, self-issued JWT access and refresh tokens, BCrypt |
| API docs | springdoc-openapi (Swagger UI) |
| Frontend | React + TypeScript, built with Vite |
| Frontend libraries | React Router, TanStack Query, React Hook Form + Zod, Recharts |
| Backend tests | JUnit 5, Mockito, Testcontainers (real PostgreSQL), Spring Boot Test |
| Frontend tests | Vitest, Testing Library, Playwright (end-to-end, added later) |
| Code quality | Backend: Spotless or Checkstyle. Frontend: ESLint + Prettier |
| Containers | Docker and docker-compose |
| CI/CD | GitHub Actions |
| Hosting, phase 1 | Free tier: static host for the frontend (Vercel, Netlify or Cloudflare Pages), Docker container host for the backend (Render or Fly.io), free managed Postgres (Neon or Supabase) |
| Hosting, phase 2 | GCP (Cloud Run + Cloud SQL) or AWS later, with Terraform. Not available yet, so design for portability. |

**Version rule:** do not trust the versions above or your memory. Check official sources
(spring.io, adoptium.net, nodejs.org, postgresql.org, docker docs) and report the exact
latest stable versions you recommend, with the source URL for each. Pin them in the guide.

## 3. System design the setup must support

```mermaid
flowchart LR
  U[User browser] --> FE[React SPA]
  FE -->|HTTPS + JWT| API[Spring Boot REST API /api/v1]
  API --> DB[(PostgreSQL)]
  API -->|cached| FX[Exchange-rate API]
  GH[GitHub Actions] -->|build, test, image| REG[Container registry]
  REG --> HOST[Backend host]
  GH --> STATIC[Static frontend host]
```

Backend layering: `controller` -> `service` -> `repository`, plus a framework-free `domain`
package holding the rollover engine (pure Java, no Spring imports) so it is easy to unit test.

Configuration comes only from environment variables (twelve-factor), so the same Docker image
can later move from a free host to GCP or AWS without code changes.

## 4. Repository layout the guide must create or describe

```
rollover-budget/
  backend/            Spring Boot app (Maven)
  frontend/           Vite + React + TypeScript
  docs/               plans, ADRs (docs/adr), diagrams, this setup guide
  .github/workflows/  CI and CD pipelines
  docker-compose.yml  PostgreSQL (and later API + frontend) for local development
  .env.example        every variable with a safe placeholder, no real secrets
  .gitignore
  README.md
```

## 5. What `docs/ENVIRONMENT_SETUP.md` must contain

Write it for a developer who is capable but wants exact commands. First detect my operating
system and write the commands for that OS only. If you cannot detect it, ask me once.

1. **Prerequisites checklist** with the pinned version of each tool: Git, a GitHub account and
   SSH key or credential helper, JDK (installed through a version manager such as SDKMAN where
   possible), Maven Wrapper note, Node.js LTS (through fnm or nvm), a package manager choice
   (npm), Docker Desktop or Docker Engine, an IDE note (IntelliJ IDEA or VS Code), and optional
   API tools (curl, HTTPie or Postman).
2. **Install steps**, in order, one block per tool, each followed by a **verification command
   and the output I should expect**.
3. **Repository bootstrap**: create the GitHub repo, clone, add the folder layout, first commit
   conventions (conventional commits), branch strategy (short-lived branches, pull requests into
   `main`), and recommended branch protection settings.
4. **Backend bootstrap**: the exact Spring Initializr settings (project, language, Spring Boot
   version, group, artifact, packaging, Java version) and the dependency list to select: Spring
   Web, Spring Security, Spring Data JPA, Validation, Actuator, Flyway, PostgreSQL Driver,
   OAuth2 Resource Server, Testcontainers. Plus the extra dependencies to add by hand
   (springdoc-openapi, Caffeine cache) and the commands to build and run.
5. **Frontend bootstrap**: the Vite command with the React + TypeScript template, the
   libraries to add (section 2), ESLint and Prettier setup, Vitest setup, and the dev-server
   proxy to the backend so there are no CORS problems locally.
6. **Local infrastructure**: a complete `docker-compose.yml` for PostgreSQL (named volume,
   health check, credentials from `.env`), and the `.env.example` file.
7. **First CI workflow**: a minimal `.github/workflows/ci.yml` that checks out the code, sets up
   Java and Node with caching, then builds and tests backend and frontend. It must go green on
   the empty skeleton.
8. **Smoke test**: how I prove everything works end to end: backend starts and
   `/actuator/health` returns UP, Swagger UI opens, the frontend loads and can call the
   backend, `docker compose up` brings the database up, tests pass, and the CI run is green.
9. **Troubleshooting**: the five most likely problems per tool (port conflicts, wrong JDK on
   PATH, Docker not running, Node version mismatch, Testcontainers cannot reach Docker) and
   their fixes.
10. **Definition of done checklist** I can tick off, and a short "what comes next" pointing at
    Milestone 1 (the rollover engine).

## 6. Rules for you, Antigravity

- Write only `docs/ENVIRONMENT_SETUP.md` (and, if useful, `.env.example` and the compose and CI
  file contents as code blocks inside the guide). Do not create the actual project.
- Never put real secrets, passwords or tokens in any file. Use obvious placeholders.
- Do not assume I have a credit card for any paid service. Everything in phase 1 must be free.
- Keep commands copy-pasteable and idempotent where possible.
- If something is ambiguous, list it under a final "Open questions for the owner" heading
  instead of guessing.
- Finish by summarizing in five lines: tools to install, estimated setup time, and anything
  you need me to decide.
