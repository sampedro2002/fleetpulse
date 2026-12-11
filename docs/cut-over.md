# Cut-over plan (draft) — FTW-155

Sprint-Refactor core migration (epic FTW-137, Jira tasks FTW-138/139/147/154/155
and the backend tasks FTW-139/147/144 owned by agy). This draft is prepared
before the sprint lands: the README update and the smoke test happen after the
rest of the sprint is merged into `origin/refactor`.

## 1. `dev` vs `refactor` at cut-over time

Backlog check (run again at cut-over, the sprint may have moved both branches):

```bash
git diff --stat origin/refactor origin/dev
git log origin/refactor..origin/dev --oneline --since=2026-12-11
```

Result at the time of this draft: `git log origin/refactor..origin/dev`
returned nothing after `2026-12-11` — nothing was merged to dev during the
sprint window. Overall, dev is 420 commits ahead of refactor on pre-sprint
history; `git diff --stat origin/refactor origin/dev` lists 730 files
(≈52k added lines): the OpenAPI contract under `contracts/`, the docs tree
(`docs/adr`, `docs/devops`, `docs/security`, `docs/specs`, `docs/spikes`),
`core-api`, `api-gateway`, `gps-gateway`, `web-security`, `assistant`, `cms`,
the frontend apps (`apps/fleet`, `apps/landing`, `apps/customer`),
`frontend/packages/ui`, `infra/`, `terraform/`, the Gradle root and the
lockfile. Those are next-sprint migrations (section 3), not part of this
sprint's cut-over.

## 2. When `refactor` replaces `dev` as the integration branch

The user decides the date, once every FTW-137 task is merged into
`origin/refactor`. Exact steps:

1. Repoint branch protection and open PR branches from `dev` to `refactor`.
   Required checks: `CI` and `Commit messages` (FTW-138/FTW-154).
2. Change the repository default branch from `dev` to `refactor`.
3. Re-enable the SonarCloud quality-gate job in `.github/workflows/ci.yml`
   (deferred in FTW-154, `# shortcut` marker) so `refactor` does not pollute
   the dev gate before the switch; the JaCoCo XML from FTW-139 is ready, and
   coverage upload follows with Sonar.
4. Re-enable the deploy workflows (`.github/workflows/deploy.yml`,
   `release-apps.yml`) and the ZAP baseline in `security.yml` once there is a
   QA environment to scan (`.zap/rules.tsv`, `QA_BASE_URL` variable).

Until the cut-over, `dev` keeps receiving unrelated merges: rebase this
sprint's branches onto `origin/refactor`, never onto `dev`.

## 3. Next-sprint migrations (ready-to-paste table for the user)

Agents have no Jira access: create these issues and fill in the Jira keys and
owners. Dev source paths are as on `origin/dev`.

| Migration | Jira issue | Dev source path | Owner |
| assistant | | `backend/services/assistant/` | agy |
| cms | | `backend/services/cms/` | agy |
| core-api REST adapters + security (FTW-140/FTW-141/FTW-144 gate) | | `backend/services/core-api/`, `contracts/openapi/` | Daniel / Esteban |
| api-gateway (FTW-147) | | `backend/services/api-gateway/` | agy |
| landing | | `frontend/apps/landing/` | |
| Tauri / Android | | `frontend/apps/fleet/src-tauri`, `docs/spikes/ftw-25/react-tauri/` | |
| Terraform / deploy | | `infra/terraform/`, `.github/workflows/deploy.yml`, `release-apps.yml` | |
| ZAP baseline | | `.github/workflows/security.yml` (zap-baseline, `.zap/rules.tsv`) | |
| SonarCloud quality gate + coverage upload | | `.github/workflows/ci.yml` (sonarqube job), `docs/devops/sonarqube.md` | |

## 4. Ponytail debt

Table from `git grep -nE '(#|//|/\*) ?(shortcut|ponytail):' origin/refactor
-- . ':!**/node_modules/**'`, limit and upgrade trigger per marker:

| File:line | Marker | Limit | Upgrade trigger |
| .github/workflows/ci.yml:10 | shortcut | single CI job for everything | CI > 10 min: split the job or add a Turborepo remote cache |
| apps/web/vite.config.ts:4 | shortcut | dev-only proxy to :8080 | web and API served from different origins: add CORS/ALB routing |

All markers carry a trigger; none flagged `no-trigger`.

Note: FTW-154 added four intentional deferrals in
`.github/workflows/ci.yml` (SonarCloud job, coverage upload, Playwright e2e
step, JaCoCo artifact upload), all to be re-enabled at cut-over. They appear
as `# shortcut` comments in that file on the feature branches, not yet on
`origin/refactor`, so they are not in the table above.

## 5. Smoking test (after FTW-152, FTW-153 and FTW-150 land)

Run on a clean clone in a temp folder:

1. `pnpm install`
2. `docker compose -f infra/compose.yaml up -d`
3. `pnpm dev`
4. Log in through Keycloak.
5. Open the vehicle list.
6. Open the live map and check it moves with the GPS simulator.

Write pass/fail per step here. The user records the video. Not executed yet:
this draft is prepared before those tasks land.
