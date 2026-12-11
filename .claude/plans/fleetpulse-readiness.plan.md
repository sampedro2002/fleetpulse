# Plan: FleetPulse monorepo — skeleton to ready-to-code

**Source**: ECC `architect` evaluation (2026-12-10) of this repo, filtered with ponytail (smallest complete change, YAGNI).
**Branch**: `refactor` (worktree `fleetpulse-refactor`)
**Complexity**: Medium (~1 working day across two agents)
**Status**: WAITING FOR USER GO. Do not start implementing until the user says so in your tab.

## Summary

The monorepo builds green (`pnpm turbo run build lint check-types test`: 11/11), but the
OpenAPI contract only reaches TypeScript, web and backend are not wired together, starter
leftovers remain, and there is no CI. This plan closes those gaps with the least new code,
split by folder ownership between two agents so they never edit the same file.

## Ground rules (both agents)

1. **Own only your files** (see "Ownership"). Need a change outside them? Write it under
   "Handoff notes" at the end of this file instead of editing.
2. **Ponytail**: the first option that fully works. No new abstraction, option, wrapper or
   dependency unless a task below names it. A known limit gets a one-line comment
   `shortcut: <limit>, <when to upgrade>`.
3. **No git commits, no pushes, no branch changes.** The user commits.
4. **No deleting with `rm -rf` on folders you did not create** without asking the user.
5. Every task ends with its **Validate** command passing. Paste the tail of the output
   into "Progress log" at the end of this file.
6. **Language: English for everything except chat replies to the user.** Code, identifiers,
   comments, docs, README, config, commit messages, PR titles and descriptions, branch
   names, issue text, test names, log messages and the Progress log / Handoff notes in this
   file are all written in English. Only your conversational replies to the user in your tab
   are in Spanish.

## Current state (verified)

| Area | Fact | Evidence |
|---|---|---|
| Workspaces | `apps/*`, `packages/*`, `backend` | `pnpm-workspace.yaml:1-4` |
| Package names | all `@fleetpulse/*` | `*/package.json` |
| Web | React 19 + Vite 6 + TS 7.0.2 (native tsgo, **no JS API**) | `apps/web/package.json` |
| Contract | `openapi.yaml` → `openapi-typescript` → `src/generated/openapi.d.ts` (gitignored). Pinned to TS `^5.9` because openapi-typescript needs the TS JS API | `packages/api-contract/package.json` |
| Backend | Gradle 9.9.3 wrapper, Java 21, Spring Boot 4.2.0; `libs/common`, `services/fleet-service`; run by Turbo through `scripts/gradle.mjs` | `backend/*` |
| Turbo | `check-types` and `dev` already depend on `^build` (ECC rec #2 done) | `turbo.json:18-23` |
| Tests | only `FleetServiceApplicationTests` (JUnit 5 `@SpringBootTest` context load); no web tests; `apps/e2e` test is an `echo` | `backend/services/fleet-service/src/test/...` |
| Missing | `.github/`, root `.gitattributes`, `.nvmrc`, `.env.example`, real README | tree |
| Pending user deletion | `apps/apps/` (stray Vite scaffold), 2 `.gitkeep` in backend, `backend/.gitignore`, `.npmrc` | do not touch, the user deletes them |

## Patterns to mirror

| Category | Source | Pattern |
|---|---|---|
| Package naming | `apps/web/package.json:2` | `@fleetpulse/<name>`, `workspace:*` for internal deps |
| Java package | `FleetServiceApplication.java:1` | `com.fleetpulse.<service>` |
| Gradle | `backend/build.gradle.kts` | shared config in root `subprojects {}`; plugins declared `apply false` at root, applied per module |
| Turbo per package | `backend/turbo.json`, `apps/e2e/turbo.json` | `"extends": ["//"]`, override only what differs |
| Backend tests | `FleetServiceApplicationTests.java` | JUnit 5, `@SpringBootTest` |
| Web tests | none yet | Task B3 sets the first one |
| Error handling / logging | none yet | Spring Boot defaults; do not invent a framework |

## Ownership

| Agent | Owns | Phases |
|---|---|---|
| **agy** | `backend/**`, `scripts/gradle.mjs`, `.github/**` | A, then C2 |
| **opencode** | `apps/web/**`, `apps/e2e/**`, `packages/ui/**`, `packages/eslint-config/**`, root files: `README.md`, `.gitattributes`, `.nvmrc`, `turbo.json`, `.gitignore` | B, then C1 |
| **nobody (frozen)** | `packages/api-contract/**`, `pnpm-workspace.yaml`, root `package.json`, `specs/**`, `AGENTS.md` | changes go to Handoff notes |

Phases A and B run **in parallel**. Phase C starts when both are green.

---

## Phase A — Backend consumes the contract (agy)

### A1. Generate Spring interfaces from `openapi.yaml`
- **Action**: In `backend/services/fleet-service/build.gradle.kts` add plugin
  `org.openapi.generator` (declare its version `apply false` in `backend/build.gradle.kts`
  like the Spring plugins). Configure `openApiGenerate`:
  - `generatorName = "spring"`
  - `inputSpec = "$rootDir/../packages/api-contract/openapi.yaml"`
  - `outputDir = layout.buildDirectory.dir("generated/openapi")`
  - `apiPackage = "com.fleetpulse.fleet.api"`, `modelPackage = "com.fleetpulse.fleet.api.model"`
  - `configOptions`: `interfaceOnly=true`, `useSpringBoot3=true` (jakarta), `useTags=true`,
    `skipDefaultInterface=true`, `openApiNullable=false`
  - add the generated `src/main/java` to `sourceSets.main`, and make `compileJava`
    depend on `openApiGenerate`.
- **Do not** implement a controller for `/actuator/health`: Actuator already serves it and
  a second mapping would clash. The generated `SystemApi` interface just has to compile.
  Business endpoints come later, from `specs/02-modelo-datos.md`.
- **Mirror**: plugin style in `backend/build.gradle.kts`.
- **Validate**: `cd backend && ./gradlew.bat :services:fleet-service:build` (Windows) passes, and
  `backend/services/fleet-service/build/generated/openapi/src/main/java/com/fleetpulse/fleet/api/model/Health.java` exists.

### A2. Rebuild backend when the contract changes
- **Action**: In `backend/turbo.json`, add `"../packages/api-contract/openapi.yaml"`
  to the `build` and `test` `inputs` (the yaml sits outside the package, so `$TURBO_DEFAULT$`
  does not see it).
- **Validate**: `pnpm turbo run build --filter @fleetpulse/backend --dry=json` lists the yaml among the inputs, or
  touching the yaml makes the next backend build a cache miss.

### A3. Port from the environment
- **Action**: `application.properties`: add `server.port=${PORT:8080}`. Nothing else
  (no profiles until a second environment exists).
- **Validate**: `pnpm turbo run test --filter @fleetpulse/backend` passes.

### A4. One real backend test
- **Action**: Add `HealthEndpointTests` (JUnit 5, `@SpringBootTest(webEnvironment = RANDOM_PORT)`
  + `@AutoConfigureMockMvc` or `TestRestTemplate`, whichever Spring Boot 4 ships in the
  `*-test` starters already declared). Assert that `GET /actuator/health` returns 200 and `status=UP`.
  This checks the backend against the contract's only path.
- **Validate**: `pnpm turbo run test --filter @fleetpulse/backend` passes.

**Phase A done when**: `pnpm turbo run build test --filter @fleetpulse/backend` is green.

---

## Phase B — Web wired to the API, starter cleanup (opencode)

### B1. Delete create-turbo leftovers
- **Action**: Delete `packages/ui/src/button.tsx`, `card.tsx`, `code.tsx` and the
  `generate:component` script in `packages/ui/package.json` (there is no `turbo/generators/`).
  Add a single real primitive so `check-types` still has an input: `packages/ui/src/status-badge.tsx`
  (`<span>` with a `status: string` prop, no `"use client"`, no `alert`). Grep first: nothing
  imports the old files.
- **Validate**: `pnpm turbo run lint check-types --filter @fleetpulse/ui` passes.

### B2. Dev proxy and typed client
- **Action**:
  - `apps/web/vite.config.ts`: `server.proxy = { "/actuator": "http://localhost:8080", "/api": "http://localhost:8080" }`.
    That avoids CORS in development. Comment: `// shortcut: dev-only proxy, add CORS/ALB routing when web and API are served from different origins`.
  - Add dependency `openapi-fetch` to `apps/web`. It is the one new runtime dependency, and
    it consumes the already generated `paths` type with no codegen.
  - `apps/web/src/api.ts`: `export const api = createClient<paths>({ baseUrl: import.meta.env.VITE_API_URL ?? "" })`,
    with `paths` imported from `@fleetpulse/api-contract`.
  - `apps/web/src/main.tsx`: render `<StatusBadge>` with the result of `api.GET("/actuator/health")`
    (a `useEffect` + `useState` is enough; no query library).
  - `apps/web/src/vite-env.d.ts`: `/// <reference types="vite/client" />`.
- **Validate**: `pnpm turbo run build check-types --filter @fleetpulse/web` passes. Then manually:
  `pnpm dev` and open http://localhost:5173. The page shows `UP` while the backend runs.

### B3. First web test
- **Action**: Add `vitest` (devDependency) and script `"test": "vitest run"` to `apps/web`.
  Write one test, `apps/web/src/api.test.ts`, that stubs `fetch` and checks that `api.GET("/actuator/health")`
  returns `{ status: "UP" }`. No Testing Library or jsdom until there is UI logic to test.
- **Validate**: `pnpm turbo run test --filter @fleetpulse/web` passes.

### B4. Env declaration
- **Action**:
  - `apps/web/.env.example`: `VITE_API_URL=` (empty = same origin through the proxy).
  - `turbo.json` `build.env`: `["VITE_*"]`, so cached builds are keyed by these variables.
  - Keep `.gitignore` `!.env.example` (already there).
- **Validate**: `pnpm turbo run build --filter @fleetpulse/web` passes.

**Phase B done when**: `pnpm turbo run build lint check-types test --filter @fleetpulse/web --filter @fleetpulse/ui` is green.

---

## Phase C — Repo hygiene and CI (starts after A and B are green)

### C1. Root hygiene (opencode)
- `.nvmrc`: `22`
- `.gitattributes`: `* text=auto eol=lf` plus `*.bat text eol=crlf` and `*.jar binary`
  (protects `gradlew`/`gradlew.bat` on Windows checkouts).
- Root `package.json` `format` glob: the file is frozen, so write the change
  (add `json,yaml,css`) in Handoff notes for the user.
- `README.md`: prerequisites (Node 22, pnpm 11, JDK 21; Gradle comes through the wrapper),
  the 4 commands (`pnpm install`, `pnpm dev`, `pnpm build`, `pnpm test`), the repo layout,
  and **why `api-contract` stays on TS 5.9** (openapi-typescript needs the TS JS API, which TS 7 dropped). At most one screen.
- **Validate**: `pnpm turbo run build lint check-types test` is green.

### C2. CI (agy)
- **Action**: `.github/workflows/ci.yml`, triggered on `push` and `pull_request` to `main`, `refactor`:
  `actions/checkout` → `pnpm/action-setup` (version from `packageManager`) →
  `actions/setup-node` (node 22, `cache: pnpm`) → `actions/setup-java` (temurin 21) →
  `gradle/actions/setup-gradle` → `pnpm install --frozen-lockfile` →
  `pnpm turbo run build lint check-types test`.
  One job, no matrix, no remote cache.
  Comment: `# shortcut: single job, split or add a turbo remote cache when CI > 10 min`.
- On Linux `scripts/gradle.mjs` runs `./gradlew`, so make sure it is executable:
  `git update-index --chmod=+x backend/gradlew` goes in Handoff notes for the user, because agents do not touch git.
- **Validate**: `npx --yes @action-validator/cli .github/workflows/ci.yml`, or a careful read
  if that is unavailable. The real check is the first push by the user.

---

## Deferred (ponytail: not justified yet; each has its trigger)

| Item (ECC rec) | Why not now | Do it when |
|---|---|---|
| typescript-eslint + type-aware rules (#6) | It needs the TS JS API, which TS 7 does not ship. It would mean pinning TS 5 repo-wide | typescript-eslint supports TS 7, or a type-related bug slips through |
| eslint-plugin-react-refresh | HMR works without it | a fast-refresh bug appears |
| Playwright e2e (#7) | One page that shows a status. Nothing to drive yet | the first user flow (login or vehicle list) exists |
| Testing Library / jsdom | No component logic yet | the first component with behaviour |
| Dockerfiles, docker-compose (#8) | No DB and no deploy target decided for this refactor | a DB is chosen, or deployment to QA (ALB) is scheduled |
| Spring profiles, CORS | One environment, and the proxy covers dev | a second environment or origin |
| Checkstyle / Spotless | Compiler + tests are enough for 2 Java files | a second contributor on backend |
| `.editorconfig` | Prettier + Gradle defaults cover it | mixed-indent diffs show up |
| Business endpoints | `specs/*.md` are empty | specs are written |

## Risks

| Risk | Likelihood | Mitigation |
|---|---|---|
| openapi-generator `spring` output not compatible with Spring Boot 4 / Jakarta | Medium | `interfaceOnly=true` keeps output small. If it fails, try the generator's Boot 4 option (check the generator's own docs), else `useSpringBoot3=true` + exclude what fails. Report in Handoff notes |
| openapi-fetch / vitest with TS 7 type checking | Low–Med | they do not use the TS JS API. If `check-types` fails on their `.d.ts`, keep `skipLibCheck` (already on in base.json) |
| Turbo does not track the yaml from backend | Medium | A2 adds it explicitly |
| Both agents edit the same file | Low | strict ownership table. Root `turbo.json` is opencode-only; agy edits `backend/turbo.json` only |
| `gradlew` not executable on Linux CI | High | handoff to the user (C2) |
| Lockfile conflicts when both add deps | Medium | only opencode adds JS deps (B2, B3). agy adds Gradle plugins only |

## Final validation (user, after C)

```bash
pnpm install
pnpm turbo run build lint check-types test   # all green
pnpm dev                                     # web :5173 shows "UP" from backend :8080
```

## Acceptance
- [ ] Java compiles against interfaces generated from `openapi.yaml`
- [ ] Web calls the backend through a client typed from the same contract
- [ ] One meaningful test each in backend and web
- [ ] No create-turbo starter code left
- [ ] CI workflow runs the same command as local
- [ ] Deferred list kept as-is, nothing from it built "for later"

---

## Progress log
<!-- Each agent appends: date, task id, validate output tail -->
- 2026-12-10 B1: deleted packages/ui/src/button.tsx, card.tsx, code.tsx; removed generate:component script; added src/status-badge.tsx. `pnpm turbo run lint check-types --filter @fleetpulse/ui`: 2 successful, 2 total.
- 2026-12-10 B2: added Vite proxy (/actuator, /api → localhost:8080) with shortcut comment; added openapi-fetch dep; added src/api.ts (createClient<paths>, baseUrl from VITE_API_URL); main.tsx renders StatusBadge via api.GET("/actuator/health") with useEffect/useState; added src/vite-env.d.ts. `pnpm turbo run build check-types --filter @fleetpulse/web`: 4 successful, 4 total. (Manual `pnpm dev` → localhost:5173 shows `UP` pending backend on :8080, owned by agy Phase A.)
- 2026-12-10 A1: declared `org.openapi.generator` `7.28.0` (`apply false`) in `backend/build.gradle.kts`; configured `openApiGenerate` (`spring`, `interfaceOnly=true`, `useSpringBoot3=true`, `useTags=true`, `skipDefaultInterface=true`, `openApiNullable=false`, `documentationProvider=none`) in `backend/services/fleet-service/build.gradle.kts`, wired `sourceSets.main` and `compileJava` dep. `.\gradlew.bat :services:fleet-service:build`: `BUILD SUCCESSFUL in 21s`; `Health.java` exists (`True`).
- 2026-12-10 A2: added `../packages/api-contract/openapi.yaml` to `build` and `test` `inputs` in `backend/turbo.json`. `pnpm turbo run build --filter @fleetpulse/backend --dry=json`: lists `../packages/api-contract/openapi.yaml` under inputs.
- 2026-12-10 A3: added `server.port=${PORT:8080}` in `backend/services/fleet-service/src/main/resources/application.properties`.
- 2026-12-10 A4: added `HealthEndpointTests.java` (`@SpringBootTest(webEnvironment = RANDOM_PORT)` + `RestClient` asserting `GET /actuator/health` returns `200` and `Health.status == "UP"`). `pnpm turbo run build test --filter @fleetpulse/backend`: `Tasks: 3 successful, 3 total`, `BUILD SUCCESSFUL in 18s`.
- 2026-12-10 C1: created `.nvmrc` (`22`), `.gitattributes` (`* text=auto eol=lf`, `*.bat text eol=crlf`, `*.jar binary`), rewrote root `README.md` (prereqs, 4 commands, layout, why api-contract stays on TS 5.9). `pnpm turbo run build lint check-types test` (all packages): `12 successful, 12 total` — fully green.
- 2026-12-10 C2: created `.github/workflows/ci.yml` (push/PR on `main` and `refactor`, single job with `actions/checkout@v4`, `pnpm/action-setup@v4`, `actions/setup-node@v4` node 22 + pnpm cache, `actions/setup-java@v4` temurin 21, `gradle/actions/setup-gradle@v4`, `pnpm install --frozen-lockfile`, `pnpm turbo run build lint check-types test`, and shortcut comment). `npx --yes @action-validator/cli .github/workflows/ci.yml`: exited with code 0. (`git update-index --chmod=+x backend/gradlew` already listed in Handoff notes.)

## Handoff notes
<!-- Changes needed outside your ownership, for the user or the other agent -->
- Root `package.json` is frozen; its `format` glob (prettier) needs `json,yaml,css` added (C1). That edit is yours to make.
- `git update-index --chmod=+x backend/gradlew` (C2, agy) — needed so `gradlew` is executable on Linux CI; agents do not touch git, so the user must apply it.
- Manual check pending: `pnpm dev` → http://localhost:5173 should show `UP` while the backend runs on :8080 (B2).
