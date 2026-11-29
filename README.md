# FleetPulse

FleetPulse is a multi-tenant fleet telemetry, route management, and AI-assisted logistics platform.
This monorepo houses the Spring Boot backend services, React/Astro frontend apps, shared packages, local infrastructure, and test suites.

## Repository Structure

| Path | Description |
| --- | --- |
| `backend/core-api` | Core domain API (Java 21, Spring Boot 4.1.3) |
| `backend/gps-gateway` | GPS telemetry ingestion gateway (Java 21, Spring Boot 4.1.3) |
| `backend/api-gateway` | Edge API gateway (Java 21, Spring Boot 4.1.3) |
| `backend/assistant` | AI assistant service (Java 21, Spring Boot 4.1.3) |
| `apps/fleet` | Fleet operator web app (React 18, Vite, TypeScript; Tauri later) |
| `apps/customer` | Customer portal web app (React 18, Vite, TypeScript) |
| `apps/landing` | Public landing site (Astro) |
| `apps/wasm` | Rust-to-WebAssembly route math module (placeholder) |
| `packages/ui` | Shared UI component library |
| `packages/contracts` | Shared API contracts (`openapi.yaml` OpenAPI 3.1 placeholder) |
| `automation/n8n` | n8n workflow automation definitions |
| `infra` | Local Docker Compose stack (PostgreSQL 16 + pgvector, MongoDB, Redis, Keycloak 26) |
| `tests/e2e` | End-to-end test suite |
| `tests/load` | Load and performance tests |
| `docs` | Architecture docs, sprint notes, and [Definition of Done](docs/definition-of-done.md) |
| `specs` | SDD feature specifications |

## Prerequisites

- **Node.js 24 LTS** (pinned in `.node-version`) and **pnpm** 12.23.0 (pinned by `packageManager` in `package.json`). Use pnpm only; do not run `npm install` at the root.
- **Java 21** (JDK 21). No need to install Gradle: use the wrapper `./gradlew` (Gradle 8.14.8).
- **Docker** and **Docker Compose** (for local infrastructure)

## Getting Started

1. Copy the example environment file:
   ```bash
   cp .env.example .env
   ```
2. Install JavaScript dependencies:
   ```bash
   pnpm install
   ```
3. Build all JavaScript/TypeScript workspaces:
   ```bash
   pnpm turbo run build
   ```
4. Build the backend:
   ```bash
   ./gradlew build
   ```
5. Start the local infrastructure services:
   ```bash
   docker compose -f infra/compose.yaml up
   ```

## Branch & PR Workflow

- **Environment branches:** `dev` (development) -> `test` (QA) -> `main` (production)
- **Feature branches:** `feature/FTW-<n>-<short-name>`
- **Commits & PRs:** Follow Conventional Commits with the Jira key (e.g., `feat(FTW-42): add telemetry endpoint`)
- **Container registry:** Docker Hub (ADR-022)
- **Checklist:** Every PR must meet the [Definition of Done](docs/definition-of-done.md)

## Documentation

- Confluence space: **FleetPulseWeb**
- [Definition of Done](docs/definition-of-done.md)
