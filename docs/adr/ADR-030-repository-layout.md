# ADR-030: Repository layout (frontend, backend, contracts, infra, tests, docs)

- **Status:** Proposed
- **Date:** 2026-12-04
- **Jira:** FTW-129

## Context

The repository grew with the default Turborepo and Gradle folder names (`apps/`, `packages/`, `backend/<service>/`) plus several root folders (`specs/`, `spikes/`, `automation/`). The team wants a layout where the top level immediately communicates which side of the system a file belongs to (`frontend/` or `backend/`) and where cross-cutting folders are few and obvious:

- **Inside `frontend/` or `backend/`:** everything that belongs to one side only, including its unit tests.
- **At the root:** everything that crosses both sides (`contracts/`, `infra/`, `tests/`, `docs/`).

Depends on `ADR-014` (independent frontends), `ADR-016` (hexagonal services), `ADR-024` (monorepo), `ADR-027` (microfrontends) and `ADR-028` (gRPC GPS ingestion).

## Options

1. Keep the default Turborepo/Gradle root layout (`apps/`, `packages/`, `backend/<service>/`, `specs/`, `spikes/`, `automation/`).
2. Reorganize the root into `frontend/`, `backend/`, `contracts/`, `infra/`, `tests/`, and `docs/`, keeping older ADRs and closed specs as historical records and documenting the path mapping here.

## Decision

Option 2 (Proposed): reorganize the repository into `frontend/`, `backend/`, `contracts/`, `infra/`, `tests/`, and `docs/`.

### Target layout

```text
fleetpulse/
├── frontend/                       # Everything JS/TS (pnpm + Turborepo)
│   ├── apps/
│   │   ├── fleet/                  #   React + Vite + Tauri
│   │   ├── customer/               #   React + Vite
│   │   ├── landing/                #   Astro
│   │   └── wasm/                   #   placeholder
│   └── packages/
│       └── ui/                     #   @fleetpulse/ui
│
├── backend/                        # Everything Java (Gradle)
│   ├── services/                   #   deployable: one Dockerfile each
│   │   ├── api-gateway/
│   │   ├── core-api/
│   │   ├── gps-gateway/
│   │   └── assistant/
│   └── libs/                       #   shared code, never deployed (created on first use)
│
├── contracts/                      # Shared by frontend and backend
│   └── openapi/                    #   openapi.yaml, components.yaml, paths/
│       (proto/ and events/ are added by the tasks that need them)
│
├── infra/
│   ├── Caddyfile, compose*.yaml, db/, keycloak/, terraform/
│   └── automation/n8n/             #   moved from automation/
│
├── tests/                          # System tests across frontend and backend
│   ├── e2e/                        #   Playwright
│   ├── load/                       #   k6
│   └── postman/
│
├── docs/
│   ├── adr/                        #   + ADR-030-repository-layout.md
│   ├── specs/                      #   moved from specs/
│   ├── spikes/                     #   moved from spikes/ (archived learning exercises)
│   ├── devops/, security/, sprint1/
│   └── definition-of-done.md
│
├── .github/, .husky/, gradle/
├── package.json, pnpm-workspace.yaml, pnpm-lock.yaml, turbo.json
├── settings.gradle.kts, build.gradle.kts, gradlew, gradlew.bat
└── README.md, CLAUDE.md, VERSION
```

### Old to new paths

| Old | New |
| --- | --- |
| `apps/<app>` | `frontend/apps/<app>` |
| `packages/ui` | `frontend/packages/ui` |
| `packages/contracts/*` | `contracts/openapi/*` |
| `backend/<service>` | `backend/services/<service>` |
| Gradle project `:backend:<service>` | `:backend:services:<service>` |
| `automation/n8n` | `infra/automation/n8n` |
| `specs/` | `docs/specs/` |
| `spikes/` | `docs/spikes/` |

### Where new things go

| To add | Put it in | Anything else to touch |
| --- | --- | --- |
| Web, desktop or mobile app | `frontend/apps/<app>` | Nothing (workspace glob) |
| Shared TS library | `frontend/packages/<pkg>` | Nothing |
| Java service | `backend/services/<svc>` with a `Dockerfile` | Nothing (Gradle and deploy discover it) |
| Shared Java library | `backend/libs/<lib>` without a `Dockerfile` | `implementation(project(":backend:libs:<lib>"))` in its users |
| REST endpoint, gRPC message or event | `contracts/` first | Regenerate clients and stubs |
| Service in another language | New ADR first | Its own build file inside `backend/services/<svc>` |

## Consequences

- **Good:** Clear top-level separation between frontend, backend, shared contracts, infrastructure, system tests, and documentation; Gradle and deploy auto-discover services under `backend/services/`.
- **Bad:** Gradle project paths (`:backend:services:*`) and workspace paths change once, requiring team members to run `pnpm install`, re-import Gradle in their IDE, and rebase open branches; SonarCloud module keys for backend services change unless overridden.
