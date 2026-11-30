# FleetPulse

## About

FleetPulse is a multi-tenant fleet telemetry, route management and AI-assisted logistics platform.
Companies and vehicle owners see their vehicles live on a map, plan trips, receive alerts and SOS,
stop the engine safely from the app, and share a tracking link or QR code with their customers.
This monorepo holds the Spring Boot backend services, the React and Astro frontend apps, shared
packages, the local infrastructure and the test suites. The full documentation is in the Confluence
space **FleetPulseWeb**.

## Requirements

Install these tools before you clone the repository. Check each one with its command.

| Tool | Version | Check command | Notes |
| --- | --- | --- | --- |
| Git | 2.40 or newer | `git --version` | |
| Node.js | 24 LTS (24.22.3, pinned in `.node-version`) | `node -v` | |
| pnpm | 12.23.0 (pinned by `packageManager` in `package.json`) | `pnpm -v` | Enable it with `corepack enable`. Use pnpm only; never run `npm install` at the root |
| Java | JDK 21 | `java -version` | Gradle is not installed: the wrapper `./gradlew` downloads Gradle 8.14.8 |
| Docker with Compose | Docker 24 or newer, Compose v2 | `docker compose version` | Podman also works: `podman compose version`. PostgreSQL, MongoDB, Redis and Keycloak run in containers, not on the PC |

Only for the desktop and Android builds with Tauri (later sprints): Rust with the MSVC toolchain on
Windows (`rustc --version`), Build Tools for Visual Studio 2022 with *Desktop development with C++*,
and WebView2. See Confluence *4.9 Frontend architecture* and *11.3 Frontend spike*.

## Project structure

| Path | Description |
| --- | --- |
| `backend/core-api` | Core domain API (Java 21, Spring Boot 4.1.3) |
| `backend/gps-gateway` | GPS telemetry ingestion gateway (Java 21, Spring Boot 4.1.3) |
| `backend/api-gateway` | Edge API gateway (Java 21, Spring Boot 4.1.3) |
| `backend/assistant` | AI assistant service (Java 21, Spring Boot 4.1.3) |
| `apps/fleet` | Fleet app for the account admin, vehicle owner and driver (React 18, Vite, TypeScript; Tauri for desktop and Android later) |
| `apps/customer` | Customer tracking page (React 18, Vite, TypeScript) |
| `apps/landing` | Public landing site (Astro) |
| `apps/wasm` | Rust-to-WebAssembly route math module (placeholder) |
| `packages/ui` | Shared UI component library (`@fleetpulse/ui`) |
| `packages/contracts` | Shared API contracts (`openapi.yaml` OpenAPI 3.1 placeholder) |
| `automation/n8n` | n8n workflow automation definitions |
| `infra` | Local Docker Compose stack (PostgreSQL 16 + pgvector, MongoDB, Redis, Keycloak 26) |
| `tests/e2e` | End-to-end test suite (Playwright) |
| `tests/load` | Load and performance tests (k6) |
| `docs` | Architecture decisions (`adr/`), DevOps notes, sprint notes and the [Definition of Done](docs/definition-of-done.md) |
| `specs` | SDD feature specifications (`FTW-xx.md`) |
| `spikes` | Short learning exercises (for example `spikes/ftw-25`, FTW-25), outside the pnpm workspaces. Install each one with `pnpm install --ignore-workspace` inside its folder |

Root files: `package.json`, `pnpm-workspace.yaml` and `turbo.json` (JavaScript workspaces and
Turborepo), `settings.gradle.kts`, `build.gradle.kts` and `gradlew` / `gradlew.bat` (backend
build), `.env.example` (environment variables), `.node-version` (Node.js version) and
`.github/` (PR template and code owners).

## Run locally

1. Clone the repository and enter the folder:
   ```bash
   git clone https://github.com/sampedro2002/fleetpulse.git
   cd fleetpulse
   ```
2. Copy the example environment file (it only has local placeholders; never commit `.env`):
   ```bash
   cp .env.example .env
   ```
   On Windows PowerShell: `Copy-Item .env.example .env`
3. Start the local infrastructure:
   ```bash
   docker compose -f infra/compose.yaml up -d
   ```
4. Install the JavaScript dependencies and build every workspace:
   ```bash
   pnpm install
   pnpm turbo run build
   ```
5. Build the backend (on Windows use `.\gradlew` instead of `./gradlew`):
   ```bash
   ./gradlew build
   ```
6. Start the app you are working on:
   ```bash
   pnpm --filter @fleetpulse/fleet dev      # fleet app
   pnpm --filter @fleetpulse/customer dev   # customer page
   pnpm --filter @fleetpulse/landing dev    # landing page
   ./gradlew :backend:core-api:bootRun --args='--server.port=8081'   # a backend service
   ```

Frontend-only mode: steps 3 and 5 are not needed to work on the screens; run step 4 and the `dev`
command of the app.

### Local ports

| Port | Service |
| --- | --- |
| 5173 | Fleet app (Vite). A second Vite app takes the next free port, usually 5174 |
| 4321 | Landing page (Astro) |
| 8080 | Keycloak (admin console at http://localhost:8080) |
| 8081 | Backend service started with `--server.port=8081` (Spring Boot uses 8080 by default, which Keycloak already uses) |
| 5432 | PostgreSQL 16 + pgvector |
| 27017 | MongoDB |
| 6379 | Redis |

Stop the infrastructure with `docker compose -f infra/compose.yaml down` (add `-v` to delete the
local data).

## Tests

```bash
pnpm turbo run test   # frontend (Vitest; today the scripts are placeholders)
pnpm turbo run lint   # TypeScript checks
./gradlew test        # backend unit and integration tests (JUnit 5)
./gradlew check       # backend tests and checks, as in CI
```

End-to-end tests go in `tests/e2e` (Playwright) and load tests in `tests/load` (k6). The test
levels, the five demo cases and the story to test matrix are in Confluence *8.1 QA test plan and
acceptance matrix*.

## Contributing

These rules come from Confluence *6.1 Delivery pipeline* (FTW-9) and the
[Definition of Done](docs/definition-of-done.md).

1. **Branches:** create your branch from `dev` with the Jira key: `feature/FTW-<n>-<short-name>`.
   ```bash
   git switch dev
   git pull
   git switch -c feature/FTW-31-english-docs
   ```
2. **Commits:** Conventional Commits that reference the Jira key. Both shapes are accepted:
   `feat(FTW-42): add telemetry endpoint` (key in the scope) or
   `feat(api): FTW-16 add vehicles contract` (key at the start of the subject).
   Allowed types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `ci`, `build`, `perf`,
   `style`, `revert`.
   A **commit-msg hook** (Husky + commitlint) rejects any message without `FTW-<n>`; it is
   installed by `pnpm install` (the `prepare` script). To check a message by hand:
   ```bash
   pnpm exec commitlint --edit .git/COMMIT_EDITMSG
   ```
   GitHub merge commits (`Merge pull request ...`) are ignored by the hook and by CI.
3. **Jira key:** write it in capitals with a hyphen (`FTW-31`, not `ftw-31` or `FTW31`) in the
   branch, the commits and the PR title. Only then do they appear in the Jira task.
4. **Pull requests:** open the PR to `dev`, fill the PR template and ask for a review. A PR is merged
   with **1 approval and green CI** (build, lint, unit and integration tests).
5. **Protected branches:** nobody pushes directly to `dev`, `test` or `main`. Changes reach `test`
   (QA) with a PR from `dev`, and `main` (production) with **one weekly PR** from `test`, approved
   by Thursday 18:00.
6. **Definition of Done:** every PR meets [docs/definition-of-done.md](docs/definition-of-done.md):
   peer review, green CI, Jira key, documentation updated and no secrets in the diff.

The container registry is Docker Hub (ADR-022).

## Documentation

- Confluence space: **FleetPulseWeb** (requirements, UX/UI, architecture, QA, DevOps, training)
- Architecture decisions: [docs/adr](docs/adr/README.md)
- Delivery pipeline: [docs/devops/6.1-pipeline.md](docs/devops/6.1-pipeline.md)
- Infrastructure: [docs/devops/6.2-infrastructure.md](docs/devops/6.2-infrastructure.md)
- [Definition of Done](docs/definition-of-done.md)
