# ADR-029: Design principles and where they are applied

- **Status:** Proposed
- **Date:** 2026-12-01
- **Jira:** FTW-35, FTW-57
- **Course:** 1.3 items 10 and 15

## Context
Course item 10 asks for at least four design principles, and the professor reported that SOLID is mandatory. The team needs one place that states where each principle shows in the code so it can be reviewed and defended (`FTW-106`).

## Options
1. SOLID plus DRY, KISS, and YAGNI as the four counted principles, with GRASP as extra guidance.
2. Also count GRASP and list additional principles.

## Decision
Option 1 (Proposed, review by Bruno and Daniel): adopt SOLID (mandatory), DRY, KISS, and YAGNI as the four counted principles, with GRASP as extra guidance. Four principles satisfy item 10; GRASP helps decide where a responsibility belongs without complicating the defense.

| Principle | Where it is applied | How it is checked |
| --- | --- | --- |
| SOLID – Single responsibility | `gateway.coban.Gps103Parser` only parses GPS103 text; `commands.domain.SafeParkedPolicy` only decides whether a vehicle is safely parked (4.5); `SendCommandUseCase` only orchestrates the command | Unit tests per class; code review |
| SOLID – Open/closed | `alerts.domain.AlertRule` interface with `OverSpeedRule`, `LowBatteryRule`, `NoSignalRule`, `OffRouteRule`, and `EngineOnRule`: a new alert is a new class, the evaluator does not change | One test per rule |
| SOLID – Liskov substitution | `CobanPositionSource`, `PhonePositionSource`, and `OsmandPositionSource` all produce the same `Position`, so the Position publisher treats them alike | The same contract test runs for the three sources |
| SOLID – Interface segregation | Small ports instead of one big repository: `VehicleCatalogPort` and `LiveStatePort` today (FTW-43, FTW-129); `SaveCommandPort`, `AppendAuditEventPort` and `PublishLiveStatePort` later | ArchUnit (`FTW-57`): every class in `application.port` is an interface, and use cases never import `adapters` |
| SOLID – Dependency inversion | Use cases depend on ports; Spring wires the adapters in `adapters.config` (`JdbcVehicleCatalogAdapter` and `RedisLiveStateAdapter` today; `PostgresCommandAdapter` and `DynamoAuditAdapter` later) | ArchUnit (`FTW-57`, `HexagonalArchitectureTest`): `domain` and `application` never import `adapters`, Spring or JPA |
| DRY | One error format (`code`, `message`, `details`) in a single `@RestControllerAdvice`; the five live channel names defined once and used by the GPS gateway, the Core API, and the apps (4.7, 5.3); frontend API types generated from `packages/contracts/openapi.yaml` | Code review; a contract test compares channel names |
| KISS | Redis publish and subscribe instead of a message broker; one REST style with GraphQL only for the dashboard reads; gRPC not used (`ADR-028`) | Each new technology needs an ADR |
| YAGNI | Only the Coban GPS103 model, no custom reports or exports, medallion pipeline optional (`ADR-011`); features are built only when a user story asks for them | Every PR links a Jira task with a story (`FTW-34`) |
| GRASP (guidance) | Information expert: `Vehicle.canReceiveCommands()` decides command eligibility because the vehicle knows its device; Controller: REST controllers stay thin and call one use case | Code review |

## Consequences
- **Good:** The architecture defense (`FTW-106`) can point to concrete classes, ArchUnit rules (`FTW-57`), the PR template (`FTW-34`), and tests.
- **Bad:** Still Proposed (review by Bruno and Daniel). The class names above are the target names for Sprints 2 to 5; if the code uses other names, this table must be updated in the same PR.
