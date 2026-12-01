# FTW-87: Engine stop with reason, two confirmations, driver requests and GPS confirmation

| Field | Value |
| --- | --- |
| Jira | [FTW-87](https://brunosapedro123.atlassian.net/browse/FTW-87) |
| Owner | Esteban Narváez (Backend) |
| Sprint | Sprint 5 - Engine Lock & Multi-platform |
| Spec status | Implemented |
| Course requirement | #3 and #26 (Jira labels `req-03`, `req-26`) |
| Product requirement | US-12 and US-13 (HU-12 and HU-13), rules RN-05, RN-09, RN-10, RN-23 and RN-24 |
| Branch | `feature/FTW-87-engine-stop` |

## 1. Context

The prototype refused the engine stop above 20 km/h. US-12 replaces that rule: the stop is
accepted at any speed, stays PENDING and cancelable, and is sent to the GPS device only when the
vehicle is safely parked and the user confirms again. Drivers without the direct permission send a
request that an account admin or the vehicle owner approves or rejects.

The Core API is a skeleton today. This task adds the first business module, `commands`, with the
three hexagonal layers of ADR-016 (Confluence FleetPulse Platform, 11. Arquitectura):

```text
backend/core-api/src/main/java/com/fleetpulse/coreapi/commands/
  domain/        VehicleCommand, EngineRequest, Reason, SafeParkedPolicy, CommandPolicy (no Spring)
  application/   VehicleCommandService, EngineRequestService and their ports (no Spring)
  adapters/      web (REST), memory (temporary stores), device, notification, scheduling, config
```

Depends on: sequence diagrams 4.5 (FTW-15), REST API 4.6 (FTW-16), tables `vehicle_command` and
`engine_request` of `infra/db/postgres/schema.sql` (5.1) and the audit log of 5.4.

## 2. Requirement

- **Course requirement:** #3 and #26: the engine lock feature with its business rules enforced
  on the server and tested.
- **Product requirement:** US-12 (engine and door commands) and US-13 (request and approval).
- **In scope:**
  - Reason (3 to 300 characters) and two confirmations for `ENGINE_STOP`, one confirmation for
    `ENGINE_RESTORE`, `DOORS_LOCK` and `DOORS_UNLOCK`.
  - Who may command: account admin (any vehicle of the account), vehicle owner (own), driver with
    the direct permission (own). Phone-only vehicles answer 422 (RN-23).
  - `ENGINE_STOP` saved as PENDING at any speed, cancelable, with `reconfirmationRequired` once the
    vehicle is safely parked (online, latest valid position under 30 s, 0 km/h).
  - `/reconfirm` checks the safe parked state again before the command is SENT.
  - Engine requests: create, approve with two confirmations, reject, expire after 10 minutes.
  - Device result: CONFIRMED or FAILED only from the device answer; final states never go back and
    a repeated answer changes nothing (RN-10).
  - Every transition appended to the audit log through `AppendAuditEventPort`.
- **Out of scope:**
  - PostgreSQL persistence of commands and requests: the module uses in-memory stores behind its
    ports until the Core API is connected to the databases (FTW-43).
  - Immutable audit storage in DynamoDB (FTW-86, FTW-96). The in-memory audit log is append-only.
  - Keycloak token and `@PreAuthorize` checks (FTW-94). Until then the web adapter reads the user
    id from the `X-User-Id` header; the API gateway already rejects calls without a valid token.
  - WebSocket push on `vehicle.{id}.commands` (FTW-60): the notification adapter logs the event.
  - GPS103 message to the Coban and its timeout (GPS gateway, FTW-99): the device adapter logs it.
  - Read-only account check (RN-25), it belongs to the account module.
  - Hexagonal rules with ArchUnit for the whole Core API (FTW-57).

## 3. Contract

Source of truth: Confluence 4.6 REST API (`paths/commands.yaml`). Base path `/api/v1`. Errors use
`{ "code", "message", "details" }`.

| Method | Path | Body | Success | Errors |
| --- | --- | --- | --- | --- |
| GET | `/vehicles/{vehicleId}/commands` | | 200 list of `Command` | 403, 404 |
| POST | `/vehicles/{vehicleId}/commands` | `CommandInput { type, reason, confirmations }` | 202 `Command` | 400, 403, 404, 422 |
| POST | `/vehicles/{vehicleId}/commands/{commandId}/cancel` | | 200 `Command` (CANCELED) | 403, 404, 409 |
| POST | `/vehicles/{vehicleId}/commands/{commandId}/reconfirm` | | 202 `Command` (SENT) | 403, 404, 409 |
| POST | `/vehicles/{vehicleId}/engine-requests` | `{ reason }` | 201 `EngineRequest` (WAITING) | 400, 403, 404, 422 |
| GET | `/engine-requests` | | 200 waiting requests the user may answer | |
| POST | `/engine-requests/{requestId}/approve` | `{ confirmations }` | 202 `Command` (PENDING) | 400, 403, 404, 409 |
| POST | `/engine-requests/{requestId}/reject` | | 200 `EngineRequest` (REJECTED) | 403, 404, 409 |

Internal endpoints, not routed by the API gateway (it only routes `/api/**`):

| Method | Path | Caller | Purpose |
| --- | --- | --- | --- |
| POST | `/internal/v1/commands/{commandId}/device-result` | GPS gateway | `{ "accepted": true }` sets CONFIRMED, `false` sets FAILED |

Events (logged now, WebSocket in FTW-60): `vehicle.{id}.commands` with the `Command` on every
change and `account.{id}.engine-requests` with the `EngineRequest` on every change.

## 4. Acceptance criteria

From HU-12 and HU-13 (Confluence FleetPulse Platform).

| # | Given | When | Then |
| --- | --- | --- | --- |
| 1 | A Coban vehicle and a user with rights on it | `ENGINE_STOP` with a reason and two confirmations | 202, PENDING, cancelable, nothing sent to the device |
| 2 | Any user | `ENGINE_STOP` without reason or with one confirmation | 400 and nothing is saved |
| 3 | A PENDING stop | The vehicle is moving, offline or its last position is 30 s old or more | It stays PENDING and `/reconfirm` answers 409 |
| 4 | A PENDING stop | The vehicle is safely parked | `reconfirmationRequired=true`; `/reconfirm` changes it to SENT |
| 5 | A Coban vehicle | Doors lock, doors unlock or engine restore with one confirmation | SENT at once, at any speed, only if the device is online |
| 6 | A SENT command | The device confirms, then confirms again | CONFIRMED once; the second answer changes nothing |
| 7 | A PENDING command | The user cancels it | CANCELED; it can never be sent |
| 8 | A command in a final state | A late device answer arrives | The state and the audit log do not change |
| 9 | A user without rights, or a phone-only vehicle | Any command | 403 or 422 |
| 10 | A driver without the direct permission | Requests a stop with a reason | 201 WAITING; admin or owner approves with two confirmations and a PENDING stop is created, or rejects it |
| 11 | A WAITING request | 10 minutes pass | EXPIRED; it can no longer be approved |

## 5. Test plan

| Level | What is tested | Tool | Where it runs |
| --- | --- | --- | --- |
| Unit | Domain rules, one test per rule named `RNxx_...` | JUnit 5, no Spring | CI on every PR |
| Unit | Use cases with the in-memory adapters and a fixed clock | JUnit 5, no Spring | CI on every PR |
| Integration | REST mapping of status codes and error format | Spring MockMvc | CI on every PR |
| Manual | Flow of section 7 with `curl` and the `demo` profile | `curl` | Local and QA |

## 6. Observability (ODD)

- One INFO log per command and request transition with ids, type and status (no reasons or
  personal data).
- One INFO log per GPS103 message that would be sent to the device.
- Domain errors answer 4xx without a stack trace; unexpected errors stay 500 and reach Sentry once
  it is wired.

## 7. QA and production impact

- **Validation in QA:** start core-api with `SPRING_PROFILES_ACTIVE=demo`, which loads two demo
  vehicles, then run the flow of `backend/core-api/README.md`: stop while moving (PENDING),
  park, reconfirm (SENT), device result (CONFIRMED).
- **Promotion to production:** weekly `test` → `main` PR after the QA validation passes.
- **Configuration per environment:** none. The `demo` profile must not be active in production.
- **Rollback:** revert the merge commit; no data migration is involved.

## 8. Risks and open points

- The `X-User-Id` header is a temporary identity source. FTW-94 must replace it with the Keycloak
  token before the Core API is reachable from outside the compose network.
- The safe parked values (30 s, 0 km/h) and the device timeout are confirmed in the field test
  (FTW-99).
- The in-memory stores lose data on restart; FTW-43 and FTW-86 replace them through the same ports.

## 9. Links

- Jira: FTW-87 (depends on FTW-86; blocks FTW-88 and FTW-99)
- Confluence FleetPulseWeb: 4.5 Engine stop sequence diagrams, 4.6 REST API (OpenAPI)
- Confluence FleetPulse Platform: 6. Reglas e invariantes, 9. Modelo táctico, 11. Arquitectura,
  HU-12, HU-13
- Pull request: to be added when opened
