# Rollover Budget — Local Environment Setup Guide (Windows)

> **Document Version:** 1.0.0  
> **Target OS:** Windows 11 (64-bit)  
> **Primary Shell:** Windows PowerShell / PowerShell 7  
> **Status:** Draft / Ready for execution  
> **Deliverable for:** Task Brief 00 — Environment Setup

---

## 1. Operating System Detection & Prerequisites Checklist

Your environment was detected as **Microsoft Windows 11 (64-bit)**. All commands, package managers, file paths, and environment variable configurations in this document are tailored specifically for Windows PowerShell.

### Pinned Versions & Official Reference Sources

| Tool / Component | Recommended Version | Official Source URL | Role in Project |
|---|---|---|---|
| **Git for Windows** | `2.48.x`+ | [git-scm.com/download/win](https://git-scm.com/download/win) | Version control & Git Bash utilities |
| **GitHub CLI (`gh`)** | `2.67.x`+ | [cli.github.com](https://cli.github.com/) | GitHub repo creation, PRs, CI tracking |
| **Java Development Kit (JDK)** | **Eclipse Temurin 25 LTS** *(or 21 LTS)* | [adoptium.net/temurin/releases](https://adoptium.net/temurin/releases/) | Core backend runtime (Spring Boot 4.x / 3.x) |
| **Apache Maven** | `3.9.9`+ *(via `mvnw.cmd`)* | [maven.apache.org](https://maven.apache.org/) | Backend build automation & dependency management |
| **Node.js** | **v24.22.x LTS** *(or v26.x LTS)* | [nodejs.org/en/about/previous-releases](https://nodejs.org/en/about/previous-releases) | Frontend runtime environment |
| **npm** | `10.9.x`+ *(bundled with Node)* | [npmjs.com](https://www.npmjs.com/) | Frontend package manager |
| **fnm (Fast Node Manager)** | `1.38.x`+ | [github.com/Schniz/fnm](https://github.com/Schniz/fnm) | Node version manager for Windows |
| **Docker Desktop** | `4.100.x`+ | [docs.docker.com/desktop/release-notes](https://docs.docker.com/desktop/release-notes/) | Local container engine (WSL 2 backend) |
| **PostgreSQL** | `17-alpine` *(or 16-alpine)* | [postgresql.org/about/news](https://www.postgresql.org/about/news/) | Local database instance in Docker |
| **Spring Boot** | `4.1.2` *(or `3.4.x`)* | [spring.io/projects/spring-boot](https://spring.io/projects/spring-boot) | REST API framework |
| **Vite** | `8.3.x` *(or `6.x`)* | [npmjs.com/package/vite](https://www.npmjs.com/package/vite) | Frontend bundler & dev server |
| **React** | `19.3.x` | [npmjs.com/package/react](https://www.npmjs.com/package/react) | Frontend UI library |
| **springdoc-openapi** | `3.2.0` *(for SB 4)* / `2.8.5` *(for SB 3)* | [springdoc.org](https://springdoc.org/) | OpenAPI 3 / Swagger UI generator |

---

## 2. Step-by-Step Installation Commands (Windows PowerShell)

Open PowerShell as **Administrator** for installation commands, then switch to a standard PowerShell window for project setup.

### 0. PowerShell Execution Policy
Windows by default restricts running scripts (such as `npm`, `vite`, or `fnm`). Run this once in PowerShell:

```powershell
Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser -Force
```
*Verification:*
```powershell
Get-ExecutionPolicy -Scope CurrentUser
```
*Expected Output:* `RemoteSigned`

---

### Step 1: Install Git for Windows
We use `winget` (Windows Package Manager), which is pre-installed on Windows 11.

```powershell
winget install --id Git.Git -e --source winget
```

Configure your global identity and line endings (crucial on Windows to prevent Git CRLF issues):
```powershell
git config --global user.name "Your Name"
git config --global user.email "your.email@example.com"
git config --global core.autocrlf true
git config --global init.defaultBranch main
```

*Verification Command:*
```powershell
git --version
```
*Expected Output:*
```text
git version 2.48.1.windows.1 (or similar 2.4x.x)
```

---

### Step 2: Install GitHub CLI & Authenticate
```powershell
winget install --id GitHub.cli -e --source winget
```

Authenticate with your GitHub account:
```powershell
gh auth login
```
*(Select `GitHub.com` -> `HTTPS` or `SSH` -> Authenticate via browser).*

*Verification Command:*
```powershell
gh auth status
```
*Expected Output:*
```text
Logged in to github.com account <username> (keyring)
- Active account: true
```

---

### Step 3: Install Java JDK (Eclipse Temurin 25 LTS or 21 LTS)
Install the latest LTS JDK via `winget`:

```powershell
winget install --id EclipseAdoptium.Temurin.25.JDK -e --source winget
```
*(Note: If you prefer Java 21 LTS, use `--id EclipseAdoptium.Temurin.21.JDK`).*

Set or verify `JAVA_HOME` environment variable (restart PowerShell after install):
```powershell
[System.Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-25.0.0.x-hotspot", [System.EnvironmentVariableTarget]::User)
```

*Verification Command:*
```powershell
java -version
javac -version
```
*Expected Output:*
```text
openjdk version "25" 2025-09-16 (or "21.0.x")
OpenJDK Runtime Environment Temurin-25+x (build 25+x)
OpenJDK 64-Bit Server VM Temurin-25+x (build 25+x, mixed mode, sharing)
```

> **Maven Note:** We do **not** need to install standalone Maven on your system path. The project will use the self-contained Maven Wrapper (`mvnw.cmd`) committed directly in the backend directory.

---

### Step 4: Install Node.js via `fnm` (Fast Node Manager)
`fnm` is the recommended Node version manager for Windows (faster and cleaner than nvm-windows):

```powershell
winget install --id Schniz.fnm -e --source winget
```

Add `fnm` initialization to your PowerShell profile:
```powershell
if (!(Test-Path $PROFILE)) { New-Item -ItemType File -Path $PROFILE -Force }
Add-Content -Path $PROFILE -Value 'fnm env --use-on-cd | Out-String | Invoke-Expression'
```
Reload your profile or restart PowerShell:
```powershell
. $PROFILE
```

Install the latest Node.js LTS line:
```powershell
fnm install 24
fnm default 24
fnm use 24
```

*Verification Command:*
```powershell
node -v
npm -v
```
*Expected Output:*
```text
v24.22.x
10.9.x
```

---

### Step 5: Install Docker Desktop (with WSL 2)
Docker Desktop provides the container engine required for local PostgreSQL and Spring Boot Testcontainers.

1. Ensure WSL 2 is installed:
   ```powershell
   wsl --status
   ```
   If WSL is not installed:
   ```powershell
   wsl --install
   ```
2. Install Docker Desktop:
   ```powershell
   winget install --id Docker.DockerDesktop -e --source winget
   ```
3. Launch Docker Desktop from the Start Menu. In **Settings -> General**, ensure **"Use the WSL 2 based engine"** is checked.
4. In **Settings -> Advanced**, verify that non-privileged user access is enabled.

*Verification Command:*
```powershell
docker --version
docker compose version
docker run --rm hello-world
```
*Expected Output:*
```text
Docker version 28.x.x, build ...
Docker Compose version v2.3x.x (or v5.x)
Hello from Docker!
This message shows that your installation appears to be working correctly.
```

---

### Step 6: IDE / Editor Setup
- **IntelliJ IDEA** (Recommended for Spring Boot): Install Community or Ultimate via `winget install JetBrains.IntelliJIDEA.Community -e`. Install plugins: *Lombok*, *EnvFile*.
- **VS Code**: Install via `winget install Microsoft.VisualStudioCode -e`. Install extensions:
  - *Extension Pack for Java* (Microsoft)
  - *Spring Boot Extension Pack* (VMware)
  - *Prettier - Code formatter* (Prettier)
  - *ESLint* (Microsoft)
  - *Docker* (Microsoft)

---

## 3. Repository Bootstrap & Monorepo Layout

### Monorepo Structure
The repository is structured as a monorepo to keep backend, frontend, documentation, and infrastructure orchestration aligned:

```text
rollover-budget/
├── .github/
│   └── workflows/
│       └── ci.yml              # CI pipeline (build & test backend + frontend)
├── backend/                    # Spring Boot REST API (Maven Wrapper)
│   ├── mvnw.cmd                # Maven Wrapper for Windows
│   ├── pom.xml                 # Backend dependencies & build config
│   └── src/
│       ├── main/
│       │   ├── java/com/rolloverbudget/
│       │   │   ├── domain/     # Pure Java rollover engine (zero framework dependencies)
│       │   │   ├── controller/ # REST endpoints (/api/v1)
│       │   │   ├── service/    # Business services & orchestration
│       │   │   ├── repository/ # Spring Data JPA repositories
│       │   │   └── security/   # JWT auth, user details, filters
│       │   └── resources/
│       │       ├── application.yml
│       │       └── db/migration/ # Flyway SQL migrations (V1__init.sql)
│       └── test/               # JUnit 5 & Testcontainers integration tests
├── frontend/                   # React + TypeScript SPA (Vite)
│   ├── package.json
│   ├── vite.config.ts          # Vite config with backend proxy (/api)
│   ├── vitest.config.ts        # Vitest unit test configuration
│   └── src/
│       ├── api/                # TanStack Query & Axios API clients
│       ├── components/         # Reusable UI widgets
│       ├── features/           # Feature slices (periods, entries, utilities)
│       └── types/              # TypeScript interfaces matching API DTOs
├── docs/                       # Specifications, plans, ADRs
│   ├── adr/                    # Architecture Decision Records
│   └── ENVIRONMENT_SETUP.md    # This guide
├── docker-compose.yml          # Local PostgreSQL (and dev containers)
├── .env.example                # Safe environment variable template
├── .gitignore                  # Combined Git ignore definitions
└── README.md                   # Project overview, quickstart & portfolio summary
```

### Git Repository Initialization
Run the following in PowerShell from your workspace root:

```powershell
cd D:\Project\RollOverBudgeting

# Initialize git repository
git init

# Create directory structure
New-Item -ItemType Directory -Path "backend", "frontend", "docs/adr", ".github/workflows" -Force

# Create root .gitignore
@'
# Environment variables & secrets
.env
.env.local
*.env

# Operating System files
Thumbs.db
Desktop.ini
.DS_Store

# IDEs
.idea/
*.iml
.vscode/
*.suo
*.ntvs*
*.njsproj

# Backend (Maven & Java)
backend/target/
backend/.flattened-pom.xml
backend/*.log

# Frontend (Node & Vite)
frontend/node_modules/
frontend/dist/
frontend/dist-ssr/
frontend/.eslintcache
frontend/*.tsbuildinfo

# Database & Docker volume data
postgres_data/
'@ | Out-File -FilePath .gitignore -Encoding utf8
```

### Conventional Commits & Branch Strategy
- **Branch Strategy:**
  - `main`: Production-ready code. Direct pushes are blocked.
  - Feature branches: `feat/<feature-name>`, `chore/<task-name>`, `docs/<topic-name>`.
  - All changes merge into `main` strictly through Pull Requests that pass CI.
- **Commit Format:** Conventional Commits:
  - `feat: add rollover balance computation engine`
  - `test: verify carry-forward logic for negative balances`
  - `fix: correct electricity unit delta calculation`
  - `docs: add environment setup guide`
  - `chore: configure local docker-compose for postgres`

### Recommended GitHub Branch Protection Settings (Apply in GitHub Web UI)
1. Navigate to **Settings -> Branches -> Add branch protection rule**.
2. Branch name pattern: `main`.
3. Check:
   - **Require a pull request before merging** (Require 1 review or self-approval).
   - **Require status checks to pass before merging**:
     - Check: `backend-ci`
     - Check: `frontend-ci`
   - **Require branches to be up to date before merging**.
   - **Do not allow bypassing the above settings**.

---

## 4. Backend Bootstrap (Spring Boot)

### Spring Initializr Parameters
Generate the backend project via [start.spring.io](https://start.spring.io/) with these exact settings:

- **Project:** Maven
- **Language:** Java
- **Spring Boot:** `4.1.2` *(or latest stable `3.4.x` if 4.x is not yet standard in the generator)*
- **Project Metadata:**
  - **Group:** `com.rolloverbudget`
  - **Artifact:** `backend`
  - **Name:** `backend`
  - **Description:** `Rollover Budget REST API`
  - **Package name:** `com.rolloverbudget`
  - **Packaging:** `Jar`
  - **Java:** `25` *(or `21`)*
- **Dependencies to select in Initializr:**
  1. `Spring Web`
  2. `Spring Security`
  3. `Spring Data JPA`
  4. `Validation` (Bean Validation / Hibernate Validator)
  5. `Spring Boot Actuator`
  6. `Flyway Migration`
  7. `PostgreSQL Driver`
  8. `OAuth2 Resource Server` (for JWT validation)
  9. `Testcontainers` (for testing with real Postgres containers)

Extract the generated zip into the `backend/` folder.

### Additional Dependencies to Add in `backend/pom.xml`
Add OpenAPI (Swagger UI) and Caffeine Cache inside `<dependencies>`:

```xml
<!-- OpenAPI 3 & Swagger UI -->
<!-- For Spring Boot 4: version 3.2.0; For Spring Boot 3: version 2.8.5 -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>3.2.0</version>
</dependency>

<!-- In-memory cache for exchange rates -->
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

### Backend Configuration: `backend/src/main/resources/application.yml`
Create or replace `application.yml` to support 12-factor configuration via environment variables:

```yaml
server:
  port: 8080
  shutdown: graceful

spring:
  application:
    name: rollover-budget-api
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:rollover_budget}
    username: ${DB_USER:postgres}
    password: ${DB_PASSWORD:postgres_dev_password}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
    properties:
      hibernate:
        format_sql: true
  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when-authorized

springdoc:
  api-docs:
    path: /api/v1/docs
  swagger-ui:
    path: /swagger-ui/index.html
    operationsSorter: method

app:
  jwt:
    secret: ${JWT_SECRET:dev_secret_key_needs_to_be_at_least_256_bits_long_for_hmac_sha256}
    access-token-expiration-minutes: 15
    refresh-token-expiration-days: 7
```

### Build & Run Commands (Windows PowerShell)
```powershell
cd D:\Project\RollOverBudgeting\backend

# Clean build without running tests
.\mvnw.cmd clean package -DskipTests

# Run the backend locally
.\mvnw.cmd spring-boot:run
```

---

## 5. Frontend Bootstrap (React + Vite + TypeScript)

### Initialize with Vite
From the project root (`D:\Project\RollOverBudgeting`):

```powershell
npm create vite@latest frontend -- --template react-ts
cd frontend
npm install
```

### Install Core Production Libraries
```powershell
npm install react-router-dom @tanstack/react-query react-hook-form @hookform/resolvers zod recharts lucide-react axios
```

### Install Dev, Testing, Linting & Formatting Packages
```powershell
npm install -D vitest @testing-library/react @testing-library/jest-dom @testing-library/user-event jsdom @types/node prettier eslint-config-prettier eslint-plugin-prettier
```

### Configure Vite Dev Server Proxy: `frontend/vite.config.ts`
Configure the dev proxy so all `/api` and `/actuator` requests go straight to Spring Boot at `http://localhost:8080`, eliminating CORS hurdles during local development:

```typescript
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        secure: false,
      },
      '/actuator': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        secure: false,
      },
    },
  },
});
```

### Configure Vitest: `frontend/vitest.config.ts`
Create `vitest.config.ts` in `frontend/`:

```typescript
import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';
import path from 'path';

export default defineConfig({
  plugins: [react()],
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
  },
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
});
```

Create test setup file `frontend/src/test/setup.ts`:
```typescript
import '@testing-library/jest-dom';
```

Add test scripts to `frontend/package.json`:
```json
"scripts": {
  "dev": "vite",
  "build": "tsc -b && vite build",
  "lint": "eslint .",
  "test": "vitest",
  "test:run": "vitest run"
}
```

### Build & Run Commands
```powershell
cd D:\Project\RollOverBudgeting\frontend
npm run dev
npm run test:run
npm run build
```

---

## 6. Local Infrastructure: Docker & Environment Variables

### Root `docker-compose.yml`
Save this file at `D:\Project\RollOverBudgeting\docker-compose.yml`. It defines PostgreSQL with persistent storage, health checks, and automatic startup parameters:

```yaml
version: '3.8'

services:
  db:
    image: postgres:17-alpine
    container_name: rollover_budget_db
    restart: unless-stopped
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-rollover_budget}
      POSTGRES_USER: ${POSTGRES_USER:-postgres}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-postgres_dev_password}
    ports:
      - "${POSTGRES_PORT:-5432}:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER:-postgres} -d ${POSTGRES_DB:-rollover_budget}"]
      interval: 5s
      timeout: 5s
      retries: 5
    networks:
      - rollover_network

networks:
  rollover_network:
    driver: bridge

volumes:
  postgres_data:
    name: rollover_budget_postgres_data
```

### Template `.env.example`
Save this at `D:\Project\RollOverBudgeting\.env.example`. It contains safe defaults with clear placeholders:

```bash
# ==============================================================================
# Database Configuration (PostgreSQL)
# ==============================================================================
POSTGRES_DB=rollover_budget
POSTGRES_USER=postgres
POSTGRES_PASSWORD=postgres_dev_password
POSTGRES_PORT=5432

# Backend Spring Boot Settings
DB_HOST=localhost
DB_PORT=5432
DB_NAME=rollover_budget
DB_USER=postgres
DB_PASSWORD=postgres_dev_password
SPRING_PROFILES_ACTIVE=dev

# ==============================================================================
# Security & JWT Tokens
# NOTE: In production, generate a secure random 256-bit string
# ==============================================================================
JWT_SECRET=super_secret_dev_jwt_key_must_be_at_least_256_bits_long_for_hmac_sha256!

# ==============================================================================
# External Integrations (Optional in M0/M1)
# ==============================================================================
EXCHANGE_RATE_API_KEY=your_free_exchange_rate_api_key_here
```

To initialize your local `.env`:
```powershell
Copy-Item .env.example .env
```

---

## 7. First CI Workflow: `.github/workflows/ci.yml`

Create `.github/workflows/ci.yml`. This pipeline runs on every Pull Request and merge to `main`, caching Maven and npm dependencies, running all tests, and verifying that both frontend and backend build cleanly:

```yaml
name: Continuous Integration

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  backend-ci:
    name: Backend Build & Test (Spring Boot)
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 25
        uses: actions/setup-java@v4
        with:
          java-version: '25'
          distribution: 'temurin'
          cache: maven

      - name: Grant execute permission for mvnw
        run: chmod +x backend/mvnw

      - name: Build and Test with Maven
        working-directory: backend
        run: ./mvnw clean test

  frontend-ci:
    name: Frontend Lint, Test & Build (React + Vite)
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up Node.js 24
        uses: actions/setup-node@v4
        with:
          node-version: 24
          cache: 'npm'
          cache-dependency-path: frontend/package-lock.json

      - name: Install dependencies
        working-directory: frontend
        run: npm ci

      - name: Run ESLint
        working-directory: frontend
        run: npm run lint

      - name: Run Vitest unit tests
        working-directory: frontend
        run: npm run test:run

      - name: Build production bundle
        working-directory: frontend
        run: npm run build
```

---

## 8. End-to-End Smoke Test Checklist

Once the skeletons are created, execute these verification steps in order to confirm everything is connected:

### Step 1: Start PostgreSQL via Docker Compose
```powershell
cd D:\Project\RollOverBudgeting
docker compose up -d db
```
*Verification:*
```powershell
docker compose ps
```
*Expected Output:* Status shows `Up (healthy)`.

### Step 2: Start Backend & Verify Health
In a new terminal:
```powershell
cd D:\Project\RollOverBudgeting\backend
.\mvnw.cmd spring-boot:run
```
*Verification Command:*
```powershell
curl.exe http://localhost:8080/actuator/health
```
*Expected Output:*
```json
{"status":"UP"}
```

### Step 3: Verify Swagger UI (OpenAPI)
Open in browser:
```text
http://localhost:8080/swagger-ui/index.html
```
*Expected Output:* Swagger UI renders without errors, displaying the API documentation.

### Step 4: Start Frontend Dev Server
In a new terminal:
```powershell
cd D:\Project\RollOverBudgeting\frontend
npm run dev
```
Open in browser: `http://localhost:5173`.  
*Expected Output:* Vite + React default welcome screen loads.

### Step 5: Verify Frontend Dev Proxy
In the browser console on `http://localhost:5173`, run:
```javascript
fetch('/actuator/health').then(r => r.json()).then(console.log)
```
*Expected Output:* `{status: 'UP'}` logged to the console without any CORS errors.

### Step 6: Test Suite Verification
```powershell
# Backend tests
cd D:\Project\RollOverBudgeting\backend
.\mvnw.cmd test

# Frontend tests
cd D:\Project\RollOverBudgeting\frontend
npm run test:run
```
*Expected Output:* All tests pass with zero failures.

---

## 9. Troubleshooting Guide (Windows-Specific)

### 1. Port 5432 Conflict (PostgreSQL)
- **Symptom:** `Error starting userland proxy: listen tcp4 0.0.0.0:5432: bind: address already in use`.
- **Cause:** A local installation of PostgreSQL service is already running on Windows.
- **Fix:**
  Find the process holding port 5432:
  ```powershell
  Get-NetTCPConnection -LocalPort 5432 | Select-Object OwningProcess, LocalAddress, LocalPort
  ```
  If it's the native Windows postgres service, stop it:
  ```powershell
  Stop-Service postgresql* -Force
  ```
  Or change `POSTGRES_PORT=5433` in your `.env` and `docker-compose.yml`.

### 2. Wrong JDK on PATH or `JAVA_HOME` Mismatch
- **Symptom:** `javac: file not found` or Spring Boot reports compilation with unexpected Java version.
- **Cause:** Multiple Java versions installed (e.g., an older Oracle JDK in Program Files).
- **Fix:**
  Check which Java executable is picked first:
  ```powershell
  (Get-Command java).Source
  ```
  Update your User PATH in PowerShell to prioritize Adoptium Temurin:
  ```powershell
  [Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-25.0.0.x-hotspot", "User")
  $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.0.x-hotspot"
  $env:Path = "$env:JAVA_HOME\bin;" + $env:Path
  ```

### 3. Docker Desktop Not Running or WSL 2 Backend Errors
- **Symptom:** `error during connect: In the default daemon configuration on Windows, the docker client must be run with elevated privileges`.
- **Cause:** Docker Desktop engine is not running or WSL 2 distribution is stopped.
- **Fix:**
  1. Open Docker Desktop from Windows Start Menu.
  2. Verify WSL status:
     ```powershell
     wsl --list -v
     ```
     Ensure `docker-desktop` and `docker-desktop-data` are in `Running` state.
  3. If Docker hangs on starting, restart the LxssManager service:
     ```powershell
     Restart-Service LxssManager
     ```

### 4. PowerShell Script Execution Restriction (`PSSecurityException`)
- **Symptom:** `File ...\npm.ps1 cannot be loaded because running scripts is disabled on this system`.
- **Cause:** Windows default `Restricted` PowerShell ExecutionPolicy.
- **Fix:**
  Run in PowerShell:
  ```powershell
  Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser -Force
  ```

### 5. Testcontainers Cannot Reach Docker Daemon on Windows
- **Symptom:** `IllegalStateException: Could not find a valid Docker environment`.
- **Cause:** Testcontainers looking for Docker daemon at default Unix socket or TCP address.
- **Fix:**
  1. In Docker Desktop, go to **Settings -> General** and check **"Expose daemon on tcp://localhost:2375 without TLS"**.
  2. Add to your Windows environment variables (or PowerShell profile):
     ```powershell
     [Environment]::SetEnvironmentVariable("DOCKER_HOST", "tcp://localhost:2375", "User")
     ```
  3. Alternatively, create `~/.testcontainers.properties` containing:
     ```properties
     docker.host=tcp://localhost:2375
     ```

---

## 10. Definition of Done Checklist & Next Steps

### Environment Verification Checklist
- [ ] `git --version` returns `>= 2.40`
- [ ] `java -version` returns OpenJDK `25` (or `21`) from Eclipse Temurin
- [ ] `node -v` returns Node.js `24.x` (or `26.x`) LTS
- [ ] `docker compose up -d db` starts PostgreSQL and reports `(healthy)`
- [ ] `backend/mvnw.cmd test` completes successfully
- [ ] `backend/mvnw.cmd spring-boot:run` starts, and `http://localhost:8080/actuator/health` returns `{"status":"UP"}`
- [ ] `backend` Swagger UI opens at `http://localhost:8080/swagger-ui/index.html`
- [ ] `frontend/npm run dev` starts, and `http://localhost:5173` loads
- [ ] Frontend dev proxy successfully forwards `/actuator/health` to backend
- [ ] Git commit history begins with standard conventional commits
- [ ] GitHub Actions CI pipeline passes green on initial commit

### What Comes Next: Milestone 1 (Rollover Engine)
With the environment configured and the empty skeletons verified:
1. Create branch `feat/m1-rollover-engine`.
2. Implement the pure Java domain package in `backend/src/main/java/com/rolloverbudget/domain/` with **zero Spring or external framework imports**.
3. Implement pure JUnit 5 test suite in `backend/src/test/java/com/rolloverbudget/domain/RolloverEngineTest.java` validating against the Excel spreadsheet's exact October–November 2026 data.

---

## 11. Open Questions for the Owner

Before Milestone 1 implementation begins, please confirm:

1. **Base Currency Decision:** The current Excel sheet tracks entries primarily in **THB (Baht)** with salary/income inputs in **MMK (Myanmar Kyat)**. Should the application base currency default to `THB`, with automatic/manual exchange rate conversion for `MMK`?
2. **Stockpile Purchase Model:** In the Excel sheet, stockpile purchases (e.g. rice cookers, appliances) are deducted from `spendable` up front rather than counted as daily spending. Should stockpiles be a distinct entry entity/flag (`kind = STOCKPILE`), or simply a dedicated category?
3. **Phase 1 Free Hosting Preference:** For backend Docker hosting, do you prefer **Render** (simpler Dockerfile deployment) or **Fly.io** (lower cold-start latency)? For database, do you prefer **Neon** or **Supabase**?
