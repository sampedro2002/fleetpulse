# 6.1 CI/CD (FTW-42)

Confluence page 6.1. This file lists what **Bruno has to create by hand in
GitHub** — the workflows in this repo cannot create secrets, environments or
branch protection for themselves.

Workflows (all actions pinned to a full commit SHA):

| File | Trigger | What it does |
| --- | --- | --- |
| `.github/workflows/ci.yml` | every PR and every push to `dev`, `test`, `main` | `pnpm install --frozen-lockfile` + `pnpm turbo run lint test build` (front-end) in parallel with `./gradlew build` (back-end) |
| `.github/workflows/deploy.yml` | push to `test` (QA) and push to `main` (production) | discover services with a `Dockerfile` → build/push images to Docker Hub → SSH deploy with `docker compose pull && up -d` |

## 1. Secrets to create

Repo → Settings → Secrets and variables → Actions → **New repository secret**.

| Secret | Value | Used by |
| --- | --- | --- |
| `DOCKERHUB_USERNAME` | Docker Hub user/namespace | `deploy.yml` (image tags + login) |
| `DOCKERHUB_TOKEN` | Docker Hub **access token** (not the password) | `deploy.yml` (login) |
| `QA_HOST` | Public IP or DNS of the QA EC2 | `deploy.yml` |
| `PROD_HOST` | Public IP or DNS of the production EC2 | `deploy.yml` |
| `SSH_KEY` | Private key of the deploy user, one line, `-----BEGIN/END OPENSSH PRIVATE KEY-----` included | `deploy.yml` |
| `SSH_USER` | *(optional)* SSH user; defaults to `ec2-user` when absent (Amazon Linux 2023, provisioned by FTW-48) | `deploy.yml` |

The matching **public** key must be in `~/.ssh/authorized_keys` on each instance.

> No secret value belongs in the repo: only placeholder names in
> `infra/.env.example`. Nothing here is ever printed by the workflows.

## 2. Environments to create

Repo → Settings → Environments. `deploy.yml` references them with
`environment:`, so a job cannot run until the environment exists.

| Environment | Protection rules | Secrets (per environment) |
| --- | --- | --- |
| `qa` | none initially; add *Required reviewers* later if the team wants a manual gate | `QA_HOST`, `SSH_KEY`, `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN` (repo-level secrets are inherited, per-environment ones win) |
| `prod` | **Required reviewers** → add Bruno. This is the manual approval for production | `PROD_HOST`, `SSH_KEY` |

Because `environment:` is set, the `prod` job waits for approval before
building and deploying. That is the production gate described in 6.1.

## 3. Branch protection

Repo → Settings → Branches → Add branch rule for **each** of `dev`, `test`,
`main`:

- Require a pull request before merging → **1 approval**.
- Require status checks to pass → select **`Frontend (pnpm / turbo)`** and
  **`Backend (Gradle)`** (the two `ci.yml` job names).
- Require conversation resolution before merging.
- Do **not** allow force pushes or deletions.

Branch model (6.1): every feature branch is cut from `dev`
(`feature/FTW-<n>-<short-name>`), PRs go `dev` → `test` → `main`, and the
`test` → `main` promotion is a **weekly** PR approved by Thursday 18:00.

## 4. Docker images

`deploy.yml` builds one image per backend service **that has a Dockerfile**:

```
<DOCKERHUB_USERNAME>/fleetpulse-<service>:<full commit sha>
<DOCKERHUB_USERNAME>/fleetpulse-<service>:qa          # or :prod
```

The service list is discovered at runtime from `backend/services/*/Dockerfile`, so
adding a Dockerfile is enough to publish a new service — no workflow edit.

Dockerfiles live next to each service:

| Service | File | Port (4.2) |
| --- | --- | --- |
| `core-api` | `backend/services/core-api/Dockerfile` | 8081 |
| `gps-gateway` | `backend/services/gps-gateway/Dockerfile` | 8080, TCP 5001 |
| `api-gateway` | `backend/services/api-gateway/Dockerfile` | 8080 |
| `assistant` | `backend/services/assistant/Dockerfile` | 8080 |

All four are multi-stage (Temurin 21 JDK → Temurin 21 JRE), copy only the
`*-SNAPSHOT.jar` (so the `-plain.jar` never lands in the image) and run as the
unprivileged `fleetpulse` user. `.dockerignore` keeps `node_modules`,
`**/build/` and `.git` out of the build context.

Front-end apps (`frontend/apps/*`) are not published by `deploy.yml` yet (`deploy.yml` only discovers `backend/services/*/Dockerfile`). For the manual build, push, and deploy procedure for `fleet-app` and the backend services, see the [Manual Deployment Runbook](manual-deploy.md).

### 4.1 Tag scheme (CI vs. manual)

- **CI (`deploy.yml`):** tags images with `<full-commit-sha>` and the floating environment tag `qa` or `prod`.
- **Manual runbook (`manual-deploy.md`):** tags images with `qa-<short-sha>` and promotes the exact same digest to `prod-<short-sha>` via `docker buildx imagetools create`.

### 4.2 How the images reach `compose.qa/prod.yaml`

The compose files from the FTW-5 branch interpolate four image variables
before their `fleetpulse-<svc>:<env>` defaults:

| Compose variable | Default in compose file | Value exported by `deploy.yml` |
| --- | --- | --- |
| `CORE_API_IMAGE` | `fleetpulse-core-api:qa` / `:prod` | `$DOCKERHUB_USERNAME/fleetpulse-core-api:<github.sha>` |
| `GPS_GATEWAY_IMAGE` | `fleetpulse-gps-gateway:qa` / `:prod` | `$DOCKERHUB_USERNAME/fleetpulse-gps-gateway:<github.sha>` |
| `API_GATEWAY_IMAGE` | `fleetpulse-api-gateway:qa` / `:prod` | `$DOCKERHUB_USERNAME/fleetpulse-api-gateway:<github.sha>` |
| `ASSISTANT_IMAGE` | `fleetpulse-assistant:qa` / `:prod` | `$DOCKERHUB_USERNAME/fleetpulse-assistant:<github.sha>` |

The remote script exports those four variables (shell environment beats
`.env` in Compose interpolation), so every deploy pulls **the exact sha the
run just pushed**, never a floating `:qa` / `:prod` tag. The other services
(CMS, landing, fleet, customer) have no Dockerfile yet; their defaults stay
untouched until they are published.

## 5. Deploy step and server bootstrap

The deploy job assumes the repository is already on the instance at
`~/fleetpulse` with a configured `infra/.env`. That bootstrap is **manual** and
must be done once per server (QA and PROD):

```bash
# 1. Clone as the deploy user (ec2-user on Amazon Linux 2023 / FTW-48)
git clone <repo-url> ~/fleetpulse
cd ~/fleetpulse

# 2. Create the environment file with the real secrets
cp infra/.env.example infra/.env
chmod 600 infra/.env
# edit infra/.env: POSTGRES_USER/PASSWORD, KEYCLOAK_ADMIN, etc.
# generate values with: openssl rand -hex 32

# 3. Make sure the public key of SSH_KEY is in this user's authorized_keys
```

What the remote script then does (and where it **fails on purpose**, exit 1
with a clear message, instead of guessing):

```bash
set -euo pipefail
# fails if ~/fleetpulse does not exist (bootstrap missing)
# fails if infra/compose.<env>.yaml does not exist (FTW-5 branch not merged;
#   it never falls back to infra/compose.yaml, which holds local dev settings:
#   Keycloak start-dev and default passwords must not reach QA/PROD)
# exports CORE_API_IMAGE / GPS_GATEWAY_IMAGE / API_GATEWAY_IMAGE /
#   ASSISTANT_IMAGE = <user>/fleetpulse-<svc>:<github.sha>
git fetch --prune origin && git checkout <branch> && git pull --ff-only
docker compose --env-file infra/.env -f infra/compose.<env>.yaml pull
docker compose --env-file infra/.env -f infra/compose.<env>.yaml up -d --remove-orphans
docker image prune -f
```

`infra/compose.qa.yaml` / `infra/compose.prod.yaml` come from the FTW-5
infrastructure branch. Each instance needs its own `infra/.env` (from
`infra/.env.example`, real values from Confluence 6.2) — it is never committed.

## 6. Validation already run

```text
pnpm install --frozen-lockfile              -> exit 0 (328 packages, lockfile up to date)
pnpm turbo run lint test build              -> 12/12 tasks successful, 3.4s
./gradlew build                             -> BUILD SUCCESSFUL, 28 tasks
actionlint ci.yml deploy.yml                -> 0 errors in 2 files (v1.7.7, re-run after review fixes)
npx @action-validator/cli ci.yml            -> exit 0
npx @action-validator/cli deploy.yml        -> exit 0
docker compose -f infra/compose.yaml config -q -> exit 0
```

`actionlint` could not run its `shellcheck`/`pyflakes` rules locally (those
binaries are not installed); GitHub's `ubuntu-latest` runners include
`shellcheck`, so the `run:` blocks get the extra pass on the first CI run.

## 7. References

- Confluence 6.1 (delivery pipeline) and 6.2 (AWS infrastructure).
- `docs/devops/6.1-pipeline.md`, `docs/devops/6.2-infrastructure.md`.
- actionlint: https://github.com/rhysd/actionlint
- Docker Hub access tokens: https://hub.docker.com/settings/security
