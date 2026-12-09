# Specs (Spec-Driven Development)

This folder holds one specification per Jira task, written **before** the code
(course requirement #23, SDD). Confluence: *FleetPulseWeb > 10. Planning > 10.4
Spec-Driven Development (SDD)*.

In FleetPulse, SDD means that the contract (OpenAPI, GraphQL schema, event or UI) and the
Given / When / Then acceptance criteria are agreed before the code. ODD (observability-driven
development) means that logs, metrics and Sentry errors are defined with each feature
(Confluence *9. Decisions*, open points).

## Files

| File | What it is |
| --- | --- |
| [`_template.md`](_template.md) | The template. Copy it for every task |
| `FTW-<n>.md` | The spec of one task, named with its Jira key |
| [`FTW-16.md`](FTW-16.md) | OpenAPI contract of the REST API (`packages/contracts/`) |
| [`FTW-32.md`](FTW-32.md) | Complete example: the monorepo task |
| [`FTW-36.md`](FTW-36.md) | SDD template task (this folder) |
| [`FTW-41.md`](FTW-41.md) | Keycloak realm for production and Tauri client (retroactive) |
| [`FTW-42.md`](FTW-42.md) | GitHub Actions CI/CD for QA and production (retroactive) |
| [`FTW-46.md`](FTW-46.md) | Login with Keycloak and the vehicle list in apps/fleet |
| [`FTW-47.md`](FTW-47.md) | Images on Docker Hub and manual deployment runbook for QA and PROD |
| [`FTW-48.md`](FTW-48.md) | Terraform per environment (retroactive) |
| [`FTW-50.md`](FTW-50.md) | API gateway with Spring Cloud Gateway (retroactive) |
| [`FTW-51.md`](FTW-51.md) | Shared Postman workspace with QA and PROD environments |
| [`FTW-56.md`](FTW-56.md) | CORS per environment and Keycloak resource server in core-api |
| [`FTW-57.md`](FTW-57.md) | Hexagonal structure of the backend and ArchUnit rules |
| [`FTW-89.md`](FTW-89.md) | apps/fleet packaged with Tauri for desktop and Android (QA and PROD) |

## How to use it

1. Before you move a task to **In progress**, copy the template:
   ```bash
   cp docs/specs/_template.md docs/specs/FTW-<n>.md
   ```
2. Fill every section: context, requirement (#1 to #26 and US / FR), contract, Given / When /
   Then criteria, test plan, observability, and the QA and production impact.
3. Commit the spec as the first commit of the task branch
   (`docs(FTW-<n>): add SDD spec`) and link it in the Jira task.
4. Keep the spec up to date while you work. In the PR, fill the **SDD Spec** line of the PR
   template with `docs/specs/FTW-<n>.md`.

## Rule (Definition of Ready)

From Sprint 2, **no task moves to In progress without its spec linked in Jira**. It is one item
of the Definition of Ready in Confluence *10.5 Documentation and backlog audit*. Reviewers
check that the PR matches its spec, as part of the
[Definition of Done](../definition-of-done.md) ("SDD specs updated").
Spikes and documentation-only tasks may write "not applicable" in the sections that do not
apply, but still need the spec.

## Retroactive specs

A Sprint 2 task that was merged before its spec existed (FTW-41, FTW-42, FTW-48 and FTW-50)
gets a retroactive spec written from the merged code, like `FTW-32.md`. It records the
evidence for each criterion and marks with **To confirm** anything the repository cannot
prove. It never replaces the rule above for the tasks that have not started yet.
