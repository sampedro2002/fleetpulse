# FleetPulse

FleetPulse is a multi-tenant fleet telemetry, route management, and AI-assisted logistics platform.
This monorepo houses the Spring Boot backend services, React/Astro frontend apps, shared packages, local infrastructure, and test suites.

## Repository Structure

| Path | Description |
| --- | --- |
| `backend/core-api` | Core domain API (Java 21, Spring Boot 3.5.x) |
| `backend/gps-gateway` | GPS telemetry ingestion gateway (Java 21, Spring Boot 3.5.x) |
| `backend/api-gateway` | Edge API gateway (Java 21, Spring Boot 3.5.x) |
| `backend/assistant` | AI assistant service (Java 21, Spring Boot 3.5.x) |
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

- **Node.js** 20+ and **pnpm** 10+
- **Java 21** (JDK 21) and **Gradle** (for backend services)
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
4. Start the local infrastructure services:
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
