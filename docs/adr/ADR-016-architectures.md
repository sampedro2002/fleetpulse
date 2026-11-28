# ADR-016: Architectures

- **Status:** Accepted
- **Date:** 2026-11-27

## Context
With multiple backend services and two React apps built by a 3-person team, mixing framework/database code with business logic makes testing and future changes hard.

## Options
1. **Layered/anemic MVC** where controllers and JPA/DB models leak into domain logic.
2. **Hexagonal architecture** in the backend and **MVVM** in the React apps.

## Decision
Use Hexagonal architecture (ports and adapters) in the backend services and MVVM in the React apps.

## Consequences
- **Good:** Domain logic stays decoupled from Spring/DB/UI details, making unit tests (without containers) and adapter swaps much easier.
- **Bad:** More boilerplate (ports, adapters, mappers, ViewModels) for small CRUD endpoints or simple React views.
