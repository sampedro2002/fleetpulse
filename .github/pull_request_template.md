## Summary

<!-- Describe what this PR changes and why -->

- **Jira Key:** `FTW-xx`
- **SDD Spec:** [docs/specs/FTW-xx.md](../docs/specs/)

## Environment Affected

- [ ] `dev`
- [ ] `test`
- [ ] `main`

## CI

<!-- Required checks must be green before the 1 required approval. See docs/devops/ci-cd.md and docs/devops/sonarqube.md -->
- [ ] `Frontend (pnpm / turbo)` passes
- [ ] `Backend (Gradle)` passes
- [ ] `Quality analysis` passes
- [ ] `Commit messages` passes

## Test Checklist

- [ ] `pnpm turbo run build` passes
- [ ] `pnpm turbo run lint` passes
- [ ] `pnpm turbo run test` passes
- [ ] Backend Gradle build/tests pass (`./gradlew check`)
- [ ] Manually verified locally

## Deployment

<!-- Only for PRs that change infra, workflows or a service Dockerfile -->
- [ ] No new GitHub secret or environment is required (or it is documented in [docs/devops/ci-cd.md](../docs/devops/ci-cd.md))
- [ ] Image tags bumped on purpose, never a floating tag

## Security (OWASP)

<!-- Matrix: docs/security/owasp-top-10.md and Confluence 7.2 OWASP Top 10 (2021) -->
- [ ] No security impact, or the affected OWASP risk is named here: `A0x`
- [ ] No secrets, tokens or real credentials in the diff

## Screenshots

<!-- Add screenshots or screen recordings if UI changes are included -->
