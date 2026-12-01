# FTW-50 — API Gateway (Spring Cloud Gateway)

`backend/api-gateway` is the reactive HTTP edge for the API: it validates the Keycloak JWT, applies per-route fixed-window rate limiting backed by Redis, routes requests to `core-api` and `assistant`, and adds security headers and `X-Request-Id`.

## Stack and versions

| Component | Version | Note |
| --- | --- | --- |
| Spring Boot | 4.1.3 | Root `build.gradle.kts` BOM |
| Spring Cloud train | `2025.1.5` | Built against Boot 4.0/4.1 (Framework 7.0.x); `2026.0.0` targets Boot 4.2 |
| Gateway starter | `spring-cloud-starter-gateway-server-webflux` | SCG 5.x WebFlux starter; BOM imported in `backend/api-gateway/build.gradle.kts` |

> **Property prefix:** in Spring Cloud Gateway 5.x (train `2025.1.x`), all gateway properties live under `spring.cloud.gateway.server.webflux.*`, not `spring.cloud.gateway.*`.

## Implementation

### Routes (`backend/api-gateway/src/main/resources/application.yml`)

| Route ID | Path | Upstream | Variable |
| --- | --- | --- | --- |
| `track`, `track-root` | `/api/public/track/**`, `/api/public/track` | `core-api` | `CORE_API_URI` (`http://core-api:8081`) |
| `osmand`, `osmand-sub` | `/api/osmand`, `/api/osmand/**` | `core-api` | `CORE_API_URI` (`http://core-api:8081`) |
| `api` | `/api/**` | `core-api` | `CORE_API_URI` (`http://core-api:8081`) |
| `graphql`, `graphql-sub` | `/graphql`, `/graphql/**` | `core-api` | `CORE_API_URI` (`http://core-api:8081`) |
| `ws` | `/ws/**` | `core-api` (WebSocket) | `CORE_API_URI` (`http://core-api:8081`) |
| `assistant` | `/assistant/**` | `assistant` | `ASSISTANT_URI` (`http://assistant:8080`) |

Order matters: the public routes with dedicated rate limits (`/api/public/track/**` and `/api/osmand/**`) must be declared before `/api/**`. There is **no** route to `gps-gateway` in `application.yml`; Coban GPS103 devices connect directly over TCP 5001 to `gps-gateway`.

### Security

- `SecurityConfig` (`@EnableWebFluxSecurity`): all routes require a valid JWT except `OPTIONS` preflight requests and the explicit list in `fleetpulse.gateway.security.public-paths` (`/actuator/health`, `/actuator/info`, `/healthz`, `/api/public/**`, `/api/osmand`, `/api/osmand/**`, `/api/positions`).
- JWT validation uses `issuer-uri` (`KEYCLOAK_ISSUER_URI`). Missing or invalid tokens return **401** at the edge without reaching the backend.
- Stateless edge: CSRF, HTTP Basic, form login, and logout are disabled.
- CORS is configured centrally under `spring.cloud.gateway.server.webflux.globalcors` (`CORS_ALLOWED_ORIGINS`).

### Rate limiting (custom Redis fixed window)

The gateway implements a custom **fixed-window** counter over Redis (`RedisWindowRateLimiter` + `RedisRateLimitStore`), not a sliding window or Spring Cloud Gateway's default token-bucket `RedisRateLimiter`.

Key format (`application.yml` and Confluence 5.3):

```text
ratelimit:{scope}:{key}:{bucket}
```

- `scope`: gateway route ID (`track`, `osmand`, `api`, `graphql`, `ws`, `assistant`, or `default`).
- `key`: resolved by `ClientKeyResolver` (`@Primary` bean `keyResolver`) in precedence order:
  1. `imei:<value>` from header `X-IMEI` or query parameter `imei`
  2. `user:<sub/principal>` from the authenticated JWT
  3. `ip:<addr>` from the first address in `X-Forwarded-For` or the remote socket address
- `bucket`: fixed-window index (`Instant.now().getEpochSecond() / windowSeconds`), with default `window-seconds: 60`.
- `RedisWindowRateLimiter` (`@Primary` bean `rateLimiter`) is wired into Spring Cloud Gateway's `RequestRateLimiter` default filter (`status-code: TOO_MANY_REQUESTS`, `deny-empty-key: true`) and returns `X-RateLimit-Limit`, `X-RateLimit-Remaining`, and `Retry-After` (when exhausted).
- `RedisRateLimitStore` implements `RateLimitStore` with Redis `INCR` plus `EXPIRE` only on the first increment (`count == 1`), so the window does not slide on subsequent requests.
- **Fail-open:** if Redis fails or returns empty, the request is allowed and a warning is logged so the edge does not go down.
- Configured per-route limits (`fleetpulse.ratelimit`, `window-seconds: 60`, `default-rate: 20`): `track` / `track-root`: `5`, `osmand` / `osmand-sub`: `1`, `api`: `60`, `graphql` / `graphql-sub`: `30`, `ws`: `60`, `assistant`: `30`.
- The gateway uses Redis only for rate-limit counters (no Redis Pub/Sub).

### Global filters

- `RequestIdWebFilter` (highest precedence): generates `X-Request-Id` when missing, forwards it downstream, returns it in the response (including 401 responses), and logs it explicitly.
- `SecurityHeadersWebFilter`: sets CSP, HSTS, `X-Content-Type-Options`, `X-Frame-Options`, and `Referrer-Policy`, removes `Server`, and avoids overwriting headers already set by upstream services.

## Tests

`./gradlew :backend:api-gateway:test` runs 10 tests in `ApiGatewayApplicationTests`:

| Test | Verifies |
| --- | --- |
| `healthIsPublicAndDoesNotNeedToken` | `/actuator/health` without JWT → 200 |
| `withoutTokenReturns401AndNeverReachesBackend` | Missing token → 401 and backend stub is not called |
| `invalidTokenReturns401` | Invalid JWT signature → 401 |
| `validTokenIsProxiedToCoreApi` | Valid token → 200 with upstream body |
| `exceedingRateLimitReturns429` | Request over limit → 429 + `X-RateLimit-Limit` + `Retry-After` |
| `publicTrackDoesNotRequireToken` | `/api/public/track/{token}` without JWT → 200 |
| `requestIdIsGeneratedWhenMissing` | `X-Request-Id` is generated if absent |
| `requestIdFromClientIsEchoedAndPropagated` | Client `X-Request-Id` is echoed and forwarded |
| `requestIdIsPresentOnUnauthorizedResponsesToo` | `X-Request-Id` is present on 401 responses |
| `securityHeadersArePresent` | CSP, HSTS, `nosniff`, `DENY` headers |

Test setup uses an in-process JDK HTTP stub (`com.sun.net.httpserver`), `@MockitoBean ReactiveJwtDecoder`, and an in-memory `RateLimitStore` (`InMemoryRateLimitStore`, `@Primary` in tests) with `management.health.redis.enabled=false` (no Testcontainers/Docker required).

## Docker Compose

The `api-gateway` service is defined in `infra/compose.yaml` (local) as well as `infra/compose.qa.yaml` and `infra/compose.prod.yaml`:

- Local (`infra/compose.yaml`): builds from `backend/api-gateway/Dockerfile`, publishes host port `${GATEWAY_PORT:-8081}` → container port `8080` (Keycloak uses host port `8080`), depends on `redis` and `keycloak`, and configures `CORE_API_URI`, `ASSISTANT_URI`, `KEYCLOAK_ISSUER_URI`, `REDIS_HOST`, `REDIS_PORT`, and `CORS_ALLOWED_ORIGINS`.
- `.env.example` provides local placeholders for `GATEWAY_PORT`, `CORE_API_URI`, `ASSISTANT_URI`, and `REDIS_HOST`.

## Notes on documentation alignment

- **SCG prefix:** Spring Cloud Gateway 5.x uses `spring.cloud.gateway.server.webflux.*`, not `spring.cloud.gateway.*`.
- **Gateway port:** internal port is `8080`; local host port is `8081` to avoid colliding with Keycloak on `8080`.
- **Public routes:** `/api/positions` is listed in `public-paths` and routed by `/api/**` to `core-api`; `/api/public/track/**` and `/api/osmand/**` are also routed to `core-api`.
