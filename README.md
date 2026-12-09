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
| `backend/services/core-api` | Core domain API (Java 21, Spring Boot 4.1.3) |
| `backend/services/gps-gateway` | GPS telemetry ingestion gateway (Java 21, Spring Boot 4.1.3) |
| `backend/services/api-gateway` | Edge API gateway (Java 21, Spring Boot 4.1.3) |
| `backend/services/assistant` | AI assistant service (Java 21, Spring Boot 4.1.3) |
| `frontend/apps/fleet` | Fleet app for the account admin, vehicle owner and driver (React 18, Vite, TypeScript; Tauri for desktop and Android later) |
| `frontend/apps/customer` | Customer tracking page (React 18, Vite, TypeScript) |
| `frontend/apps/landing` | Public landing site (Astro) |
| `frontend/apps/wasm` | Rust-to-WebAssembly route math module (placeholder) |
| `frontend/packages/ui` | Shared UI component library (`@fleetpulse/ui`) |
| `contracts/openapi` | Shared REST API contracts (`openapi.yaml`, `components.yaml`, `paths/`) |
| `infra/automation/n8n` | n8n workflow automation definitions |
| `infra` | Local Docker Compose stack (PostgreSQL 16 + pgvector, MongoDB, Redis, Keycloak 26) |
| `tests/e2e` | End-to-end test suite (Playwright) |
| `tests/load` | Load and performance tests (k6) |
| `tests/postman` | Shared Postman collection and environments ([README](tests/postman/README.md)) |
| `docs` | Architecture decisions (`adr/`), SDD feature specifications (`specs/`), archived spikes (`spikes/`), DevOps notes, sprint notes and the [Definition of Done](docs/definition-of-done.md) |

Root files: `package.json`, `pnpm-workspace.yaml` and `turbo.json` (JavaScript workspaces and
Turborepo), `settings.gradle.kts`, `build.gradle.kts` and `gradlew` / `gradlew.bat` (backend
build), `.node-version` (Node.js version), `.dockerignore`
(keeps Docker build contexts minimal so backend Dockerfiles only send Gradle and `backend/`), and
`.github/` (PR template and code owners). Per-image overrides like
`frontend/apps/fleet/Dockerfile.dockerignore` restrict frontend image contexts to only the
required workspace files.

## Run locally

1. Clone the repository and enter the folder:
   ```bash
   git clone https://github.com/sampedro2002/fleetpulse.git
   cd fleetpulse
   ```
2. Copy the example environment file (it only has local placeholders; never commit `infra/.env`):
   ```bash
   cp infra/.env.example infra/.env
   ```
   On Windows PowerShell: `Copy-Item infra/.env.example infra/.env`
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
   # See "Run the vehicle list locally" for the core API.
   ```

Frontend-only mode: steps 3 and 5 are not needed to work on the screens; run step 4 and the `dev`
command of the app.

### Local ports

| Port | Service |
| --- | --- |
| 5173 | Fleet app (Vite). A second Vite app takes the next free port, usually 5174 |
| 4321 | Landing page (Astro) |
| 8080 | Keycloak (admin console at http://localhost:8080) |
| 8081 | API Gateway |
| 8083 | Core API when started with the vehicle-list commands below |
| 5432 | PostgreSQL 16 + pgvector |
| 27017 | MongoDB |
| 6379 | Redis |

Stop the infrastructure with `docker compose -f infra/compose.yaml down` (add `-v` to delete the
local data).

### Run the vehicle list locally

This walkthrough checks Core API directly with a Keycloak token and `curl`.

1. From the repository root, start PostgreSQL, MongoDB, Redis and Keycloak.
   Use the defaults in `infra/.env.example` for this walkthrough.

   ```bash
   docker compose -f infra/compose.yaml up -d postgres mongodb redis keycloak
   ```

   With Podman, replace `docker compose` with `podman-compose` and run the seed command
   below with `CONTAINER_ENGINE=podman`. The Compose mounts use `z` to let containers
   read their initialization files on SELinux systems.

2. Start Core API in a separate terminal. Adjust these settings if you changed the local
   ports or passwords. Core API listens on port 8083 in this walkthrough.

   ```bash
   export SPRING_PROFILES_ACTIVE=local SERVER_ADDRESS=127.0.0.1 SERVER_PORT=8083
   export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/fleetpulse
   export SPRING_DATASOURCE_USERNAME=fleetpulse SPRING_DATASOURCE_PASSWORD=fleetpulse_dev_password
   export SPRING_MONGODB_URI=mongodb://fleetpulse:fleetpulse_dev_password@localhost:27017/fleetpulse
   export SPRING_DATA_REDIS_HOST=localhost
   export KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/fleetpulse
   ./gradlew :backend:services:core-api:bootRun
   ```

   Run `curl -fsS http://localhost:8083/actuator/health` from another terminal.
   Expect `UP` for `db`, `mongo` and `redis`.

3. Open the [local Keycloak admin console](http://localhost:8080/admin/) and select the
   `fleetpulse` realm. Create an enabled demo user with a first name, last name and email.
   Set a permanent password and leave the required actions empty.
   Create an OpenID Connect client called `fleetpulse-local-cli`
   with **Client authentication** off, **Standard flow** off and **Direct access grants** on.
   Use this test client only in local Keycloak. The web and native apps use their own clients.

4. Get a token, read its user ID (`sub`), and load the demo vehicles. These commands use
   Bash and `jq`.

   ```bash
   ISSUER=http://localhost:8080/realms/fleetpulse
   read -r -p 'Demo username: ' DEMO_USER
   read -r -s -p 'Demo password: ' DEMO_PASSWORD
   printf '\n'

   TOKEN=$(curl -fsS "$ISSUER/protocol/openid-connect/token" \
     --data grant_type=password --data client_id=fleetpulse-local-cli --data scope=openid \
     --data-urlencode "username=$DEMO_USER" --data-urlencode "password=$DEMO_PASSWORD" |
     jq -er '.access_token')
   unset DEMO_PASSWORD

   DEMO_SUB=$(curl -fsS "$ISSUER/protocol/openid-connect/userinfo" \
     -H "Authorization: Bearer $TOKEN" | jq -er '.sub')
   bash infra/db/demo/seed-vehicles.sh "$DEMO_SUB"

   curl -fsS http://localhost:8083/api/v1/vehicles -H "Authorization: Bearer $TOKEN" | jq .
   unset TOKEN
   ```

   Expect `DEMO-001` online for 30 seconds after seeding, `DEMO-002` offline, and
   `DEMO-003` without a `live` field. Refresh the demo position by rerunning the seed.
   A request without a token returns HTTP 401.

## Tests

```bash
pnpm turbo run test   # frontend (Vitest; today the scripts are placeholders)
pnpm turbo run lint   # TypeScript checks
./gradlew test        # backend unit and integration tests (JUnit 5)
./gradlew check       # backend tests and checks, as in CI
```

End-to-end tests go in `tests/e2e` (Playwright), load tests in `tests/load` (k6), and API smoke tests in `tests/postman` ([Postman workspace guide](tests/postman/README.md)). The test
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
   The **Commitlint** CI check rejects any pull request with a commit message without `FTW-<n>`.
   No Git hook is installed; if you previously had Husky enabled locally, run once:
   ```bash
   git config --unset core.hooksPath
   rm -rf .husky
   ```
   To check a message locally before pushing:
   ```bash
   pnpm exec commitlint --edit .git/COMMIT_EDITMSG
   ```
   GitHub merge commits (`Merge pull request ...`) are ignored by CI.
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
