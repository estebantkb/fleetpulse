# FTW-56: CORS per environment and Keycloak Resource Server in core-api

| Field | Value |
| --- | --- |
| Jira | [FTW-56](https://brunosapedro123.atlassian.net/browse/FTW-56) |
| Owner | Luis Tm (Backend) |
| Sprint | Sprint 2 |
| Spec status | Approved |
| Course requirement | #5 Security (Keycloak, CORS), #3 Roles and permissions |
| Product requirement | none |
| Branch | `feature/FTW-56-security` |

## 1. Context

The API gateway already validates the Keycloak token (FTW-50) and answers CORS. core-api
only protects `/api/v1/vehicles` with a `SecurityFilterChain` in
`com.fleetpulse.coreapi.vehicle.VehicleListSecurity`; every other path falls through to Spring
Boot's default chain. Defense in depth (ADR-016) asks core-api to validate the token itself,
map the Keycloak realm roles to authorities and allow only the origin of each environment.

## 2. Requirement

- **Course requirement:**
  - #5: JWT validation in every service and CORS per environment.
  - #3: the realm roles `ACCOUNT_ADMIN`, `VEHICLE_OWNER` and `DRIVER` become Spring authorities.
- **In scope:**
  - one stateless security chain for core-api
  - a realm role converter
  - CORS origins from an environment variable
  - de-duplication of CORS headers at the gateway
  - tests
- **Out of scope:** per-endpoint RBAC with `@PreAuthorize` (FTW-94), audience (`aud`) checks.

## 3. Contract

**Code and configuration:**

- New package `com.fleetpulse.coreapi.security`:
  - `SecurityConfig`: one chain. It is stateless and has CSRF disabled. It uses
    `cors(withDefaults())` and `oauth2ResourceServer(jwt)` with the converter below.
    `/actuator/health` and `/actuator/health/**` are permitted. Every other path (`/api/**`,
    and later `/graphql` and `/ws`) requires authentication.
  - `KeycloakRealmRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>>`: it reads
    `realm_access.roles` and returns `ROLE_<ROLE>`. When the claim is missing or malformed it
    returns an empty list and never throws. It is combined with the default
    `JwtGrantedAuthoritiesConverter`, so `SCOPE_*` authorities stay. The principal stays `sub`.
  - `CorsProperties`: `@ConfigurationProperties("fleetpulse.cors")` record with
    `List<String> allowedOrigins`.
  - A `CorsConfigurationSource` bean on `/**`:
    - methods GET, POST, PUT, PATCH, DELETE and OPTIONS
    - headers `*`
    - credentials true
    - max-age 3600
- `vehicle/VehicleListSecurity.java` is deleted.
- `application.yml` gets `fleetpulse.cors.allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}`.
  The value is a comma-separated list.
- `build.gradle.kts` gets `testImplementation("org.springframework.security:spring-security-test")`.
- `infra/compose.qa.yaml` and `infra/compose.prod.yaml`: the `core-api` service gets
  `CORS_ALLOWED_ORIGINS: "https://${PUBLIC_HOSTNAME:?Define PUBLIC_HOSTNAME in .env}"`.
- `backend/api-gateway/src/main/resources/application.yml` gets the default filter
  `DedupeResponseHeader=Access-Control-Allow-Origin Access-Control-Allow-Credentials Vary, RETAIN_UNIQUE`.
  Without it, the browser receives two `Access-Control-Allow-Origin` values (one from the
  gateway, one from core-api) and rejects the response.

**Environment variables:**

| Variable | Local | QA | PROD |
| --- | --- | --- | --- |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | `https://qa.<domain>` | `https://<domain>` |

## 4. Acceptance criteria

| # | Given | When | Then |
| --- | --- | --- | --- |
| 1 | No `Authorization` header | `GET /api/v1/vehicles` | 401 with `WWW-Authenticate: Bearer` |
| 2 | A valid JWT for `admin-a` | `GET /api/v1/vehicles` | 200 with the visible vehicles |
| 3 | No token | `GET /api/anything` (unmapped) | 401, not 404 |
| 4 | No token | `GET /actuator/health` | Not 401 or 403 |
| 5 | A JWT with `realm_access.roles = [ACCOUNT_ADMIN, DRIVER]` | The converter runs | Authorities `ROLE_ACCOUNT_ADMIN` and `ROLE_DRIVER` |
| 6 | Preflight with `Origin: http://localhost:5173` | `OPTIONS /api/v1/vehicles` | 200 and the origin is echoed |
| 7 | Preflight with `Origin: https://evil.example` | `OPTIONS /api/v1/vehicles` | 403 |
| 8 | `CORS_ALLOWED_ORIGINS=https://qa.example.com` | Preflight from that origin | Allowed |

## 5. Test plan

| Level | What is tested | Tool | Where it runs |
| --- | --- | --- | --- |
| Unit | `KeycloakRealmRoleConverterTests`: roles, missing claim, claim that is not a list | JUnit 5 | CI on every PR |
| Integration | `SecurityConfigTests`: criteria 1 to 4 and 6 to 8, with MockMvc and `spring-security-test` `jwt()`, on H2 with a mocked Redis (same setup as `VehicleListTests`) | JUnit 5 | CI on every PR |
| Regression | `VehicleListTests` stays green and unchanged | JUnit 5 | CI on every PR |

Commands: `./gradlew :backend:core-api:test :backend:api-gateway:test`, then `./gradlew build`.

## 6. Observability (ODD)

Spring Security logs rejected requests at DEBUG. No new metrics. A 401 rate above the
baseline in QA means a token or issuer misconfiguration.

## 7. QA and production impact

- **Validation in QA:**
  - `curl https://qa.<domain>/api/v1/vehicles` returns 401.
  - From the web app at `https://qa.<domain>/app/`, the list loads with no CORS error in the
    browser console. Check this in a browser, not with curl, because it is what proves the
    header de-duplication.
- **Configuration per environment:** `CORS_ALLOWED_ORIGINS` in the compose files.
- **Rollback:** revert the PR. The gateway still validates the JWT.

## 8. Risks and open points

- Header de-duplication must be checked in a browser.
- FTW-94 builds `@PreAuthorize` on the `ROLE_*` names defined here.

## 9. Links

- Jira: FTW-56 · Depends on FTW-41, FTW-43 · Next: FTW-94
