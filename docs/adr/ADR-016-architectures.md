# ADR-016: Architectures

- **Status:** Accepted
- **Date:** 2026-11-27

## Context
With multiple backend services and two React apps built by a 3-person team, mixing framework/database code with business logic makes testing and future changes hard.

## Options
1. **Layered/anemic MVC** where controllers and JPA/DB models leak into domain logic.
2. **Hexagonal architecture** in the backend and **MVVM** in the React apps.

## Decision
Use Hexagonal architecture (ports and adapters) in the backend services and MVVM in the React apps. These are the two counted architectures for course item 15.

| Architecture | Where in the code | Example |
| --- | --- | --- |
| Hexagonal (backend) | Each module of `backend/core-api` under `app.fleetpulse.core.<module>` has `domain` (entities and rules), `application` (use cases and ports), and `adapters` (web, persistence, messaging). The domain does not import Spring, JPA, or AWS classes (4.4) | `commands.application.SendCommandUseCase` uses ports such as `SaveCommandPort` and `AppendAuditEventPort`; `commands.adapters.persistence` implements them; `commands.adapters.web.CommandController` calls the use case |
| MVVM (React apps) | Each folder of `apps/fleet/src/features/`: the view component only draws, the view model hook holds the logic and talks to `services/` and `stores/` (4.9) | `features/live-map/LiveMapView.tsx` (view), `useLiveMap.ts` (view model), types generated from `packages/contracts/openapi.yaml` (model) |

## Consequences
- **Good:** Domain logic stays decoupled from Spring/DB/UI details, making unit tests (without containers) and adapter swaps much easier. ArchUnit rules (`FTW-57`) fail the build if `domain` imports an adapter or framework class.
- **Bad:** More boilerplate (ports, adapters, mappers, ViewModels) for small CRUD endpoints or simple React views.
