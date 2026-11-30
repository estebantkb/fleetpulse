# Core API

Business core of FleetPulse (Java 21, Spring Boot 4.1.3). Hexagonal architecture with one module per
bounded context (ADR-016, Confluence *11. Arquitectura*). Each module has three layers:

| Layer | Contains | May depend on |
| --- | --- | --- |
| `domain` | Aggregates, value objects and domain services with the business rules | Java only |
| `application` | Use cases and the ports they need (interfaces) | `domain` |
| `adapters` | REST, storage, device, notifications, scheduling and Spring wiring | `application`, `domain`, Spring |

Neither `domain` nor `application` imports Spring or `adapters`; only `adapters/config` decides which
adapter implements each port. The ArchUnit rules that enforce this for every module come in FTW-57.

## Modules

| Module | Package | Status |
| --- | --- | --- |
| Engine and door commands, engine stop requests (US-12, US-13) | `com.fleetpulse.coreapi.commands` | FTW-87, spec in [`specs/FTW-87.md`](../../specs/FTW-87.md) |

```text
commands/
  domain/        VehicleCommand, EngineRequest, Reason, SafeParkedPolicy, CommandPolicy
  application/   VehicleCommandService, EngineRequestService, port/ (11 ports)
  adapters/      web, memory, device, notification, scheduling, config, demo
```

The `memory` adapters are temporary: PostgreSQL comes with FTW-43, the DynamoDB audit log with FTW-86
and FTW-96, WebSocket with FTW-60 and the GPS gateway call with FTW-99. They replace a bean in
`CommandsConfiguration` without touching `domain` or `application`.

## Tests

```bash
./gradlew :backend:core-api:test
```

- `domain`: plain JUnit 5, one test per business rule, named after it (`RN09_engineStopStaysPendingWhileMoving`).
- `application`: the use cases with the in-memory adapters and a clock the test moves.
- `adapters/web`: the HTTP contract (status codes and error format of 4.6) with MockMvc.

## Engine stop demo (HU-12 with RN-09)

The `demo` profile loads one account with an admin, an owner, a driver without the direct permission,
a Coban vehicle and a phone-only vehicle, and adds an internal endpoint that plays the GPS gateway.
Never activate it in production.

```bash
./gradlew :backend:core-api:bootRun --args='--spring.profiles.active=demo --server.port=8081'
```

In another terminal (Linux or Git Bash):

```bash
API=http://localhost:8081
V=aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa                       # Coban vehicle
token() { printf 'Bearer e30.%s.demo' "$(printf '{"sub":"%s"}' "$1" | base64 -w0 | tr '+/' '-_' | tr -d '=')"; }
ADMIN=$(token 11111111-1111-1111-1111-111111111111)         # owner 2222..., driver 3333...
live() { curl -s -X PUT $API/internal/v1/demo/vehicles/$V/live-state \
  -H 'Content-Type: application/json' -d "{\"online\":true,\"speedKmh\":$1}"; echo; }

live 60                                                       # the vehicle is moving
curl -s -X POST $API/api/v1/vehicles/$V/commands -H "Authorization: $ADMIN" \
  -H 'Content-Type: application/json' \
  -d '{"type":"ENGINE_STOP","reason":"Vehicle reported stolen","confirmations":2}'
# 202 PENDING; copy the id into C
C=<command id>
curl -s -X POST $API/api/v1/vehicles/$V/commands/$C/reconfirm -H "Authorization: $ADMIN"
# 409 NOT_SAFELY_PARKED: the engine is never stopped while moving
live 0                                                        # parked; wait 2 seconds
curl -s $API/api/v1/vehicles/$V/commands -H "Authorization: $ADMIN"
# reconfirmationRequired: true
curl -s -X POST $API/api/v1/vehicles/$V/commands/$C/reconfirm -H "Authorization: $ADMIN"
# 202 SENT
curl -s -X POST $API/internal/v1/commands/$C/device-result \
  -H 'Content-Type: application/json' -d '{"accepted":true}'
# CONFIRMED; sending it again changes nothing (RN-10)
```

The token is only decoded here: the API gateway checks its signature before it reaches the Core API
(FTW-50), and FTW-94 adds the check inside the Core API.
