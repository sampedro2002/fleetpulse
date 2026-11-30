## Summary

<!-- Describe what this PR changes and why -->

- **Jira Key:** `FTW-xx`
- **SDD Spec:** [specs/FTW-xx.md](../specs/)

## Environment Affected

- [ ] `dev`
- [ ] `test`
- [ ] `main`

## CI

<!-- Both checks must be green before the 1 required approval. See docs/devops/ci-cd.md -->
- [ ] `Frontend (pnpm / turbo)` passes
- [ ] `Backend (Gradle)` passes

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

## Screenshots

<!-- Add screenshots or screen recordings if UI changes are included -->
