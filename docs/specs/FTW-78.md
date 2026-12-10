# FTW-78: Fleet assistant with an LLM (Spring AI)

| Field | Value |
| --- | --- |
| Jira | [FTW-78](https://brunosapedro123.atlassian.net/browse/FTW-78) |
| Owner | Bruno Sampedro (backend) |
| Sprint | Sprint 5 |
| Spec status | Implemented |
| Course requirement | #15 counted architectures (ADR-016 hexagonal backend), SDD (#23) |
| Product requirement | ADR-009: Business-plan AI assistant answering from authorized fleet data |
| Branch | `feature/FTW-78-spring-ai-assistant` |

## 1. Context

`backend/services/assistant` is an empty Spring Boot shell and the API gateway already routes
`/assistant/**` to it with JWT required (route `assistant`, 30 rps). The REST contract already
defines `POST /assistant/ask` (`AskInput`/`AskResult`, role `ACCOUNT_ADMIN`) in
`contracts/openapi/paths/assistant.yaml`. Nothing calls an LLM yet. ADR-009 wants the assistant
to answer from FleetPulse data; RAG over pgvector is FTW-80, so today the fleet context is a
stub.

## 2. Requirement

- **In scope:** `POST /assistant/ask` in the assistant service behind the gateway route:
  Keycloak JWT validated in the service (resource server + `KeycloakRolesConverter`, same pattern
  as core-api), account/user id taken from the token (`sub`), never from the body; hexagonal
  layout (`domain/`, `application/` ports + use case, `adapters/`); Spring AI 2.1.0 BOM with the
  OpenAI-compatible client so any OpenAI-compatible endpoint works; model, base URL and API key
  from `ASSISTANT_LLM_*` env vars (documented in `infra/.env.example`); bounded in-memory
  conversation memory keyed by the token subject plus `conversationId` (another user's id starts
  an empty conversation); no CORS in the service (the gateway answers it); JUnit 5 tests.
- **Out of scope:** RAG/pgvector (FTW-80), embeddings (FTW-82), semantic search
  (`/assistant/search`, FTW-80), daily report (FTW-118).

## 3. Contract

Implemented to the existing contract path `POST /assistant/ask` (gateway route `/assistant/**`).
**Change in this branch:** `AskInput` gains an optional `conversationId` and `AskResult` gains a
required `conversationId`, so a client can continue a conversation; `ask` also documents the
`401` response. Without this the task's multi-turn requirement could not be expressed. The
fallback `POST /assistant/chat` was therefore not added. Errors use the `Error` schema
(`code`, `message`).

- Request: `{ "question": string (1-500), "conversationId"?: string }`
- Response 200: `{ "answer": string, "conversationId": string }`
- 400 invalid/missing `question` or malformed JSON; 401 missing/invalid token; 403 role is not
  `ACCOUNT_ADMIN`.

## 4. Acceptance criteria

| # | Given | When | Then |
| --- | --- | --- | --- |
| 1 | A valid `ACCOUNT_ADMIN` JWT and `{ "question": "..." }` | `POST /assistant/ask` | 200 with `answer` and a new `conversationId`; the model received a system prompt with the fleet context and the question as last user message |
| 2 | A valid JWT and `{ "question": "...", "conversationId": "c1" }` sent twice | two `POST /assistant/ask` calls | the same `conversationId` is returned and the second prompt contains the first turn |
| 3 | No token, or an invalid one | `POST /assistant/ask` | 401 with the `Error` schema |
| 4 | A valid JWT with role `DRIVER` | `POST /assistant/ask` | 403 with the `Error` schema |
| 5 | A valid JWT and a blank or >500-char `question` | `POST /assistant/ask` | 400 with the `Error` schema |
| 6 | `ASSISTANT_LLM_PROVIDER=none` (default, no key) | service start / `POST /assistant/ask` | context starts; the endpoint answers 503 `ASSISTANT_UNAVAILABLE` |
| 7 | `admin-b` sends the `conversationId` of `admin-a` | `POST /assistant/ask` | the prompt has no turn of `admin-a` |

## 5. Test plan

| Level | What is tested | Tool | Where it runs |
| --- | --- | --- | --- |
| Unit | `AskAssistantUseCase` with a fake `ChatModelPort` (system prompt contains context + question, conversationId handling, memory replay); `InMemoryConversationMemoryAdapter` bounds | JUnit 5 | CI on every PR (`:backend:services:assistant:test`) |
| Integration | `AssistantControllerTests` (200/400/401/403, real security chain, LLM port mocked), `AssistantWithoutModelTests` (503 without a model), `AssistantApplicationTests.contextLoads` without an API key | Spring Boot test + MockMvc | CI on every PR |
| API contract | `contracts/openapi` paths/assistant.yaml | contract tests | Merge to `test` |
| Manual | curl through the gateway with a Keycloak token | checklist of 8.1 | QA environment |

Test case IDs from 8.1: covered by the assistant rows of the QA matrix in QA.

## 6. Observability (ODD)

No LLM call is logged with prompt content (privacy, ADR-009 tenant isolation). The service logs
the standard request log; LLM latency/errors surface as 500 through the gateway's Sentry
integration (ADR-018). No new metrics in this task.

## 7. QA and production impact

- **Validation in QA:** set `ASSISTANT_LLM_*` in the QA `.env` (key from Secrets Manager,
  `LLM_API_KEY_NAME`), call `POST /assistant/ask` through the gateway with a Business-plan
  `ACCOUNT_ADMIN` token, expect 200 + `answer`; without token expect 401.
- **Promotion to production:** weekly `test` → `main` PR.
- **Configuration per environment:** `ASSISTANT_LLM_PROVIDER` (`none` or `openai`),
  `ASSISTANT_LLM_BASE_URL`, `ASSISTANT_LLM_API_KEY`, `ASSISTANT_LLM_MODEL` (placeholders in
  `infra/.env.example`, passed by `infra/compose.qa.yaml` and `compose.prod.yaml` together with
  `KEYCLOAK_ISSUER_URI` / `KEYCLOAK_JWK_SET_URI`; never commit secrets). Memory bounds:
  `fleetpulse.assistant.max-turns` (10) and `max-conversations` (1000) in `application.yml`.
- **Rollback:** set `ASSISTANT_LLM_PROVIDER=none`; the endpoint answers 503 and no LLM cost is
  incurred.

## 8. Risks and open points

- The fleet context is a stub until FTW-80 (RAG); the system prompt already instructs the model
  to say it doesn't know outside the context, so answers stay honest but empty of fleet data.
- A provider error (429, 5xx, timeout) answers 503 `ASSISTANT_UNAVAILABLE`; the cause is only logged.
- `ASSISTANT_LLM_BASE_URL` must include `/v1` (OpenAI, NVIDIA NIM and other OpenAI-compatible APIs).
- Open point: no `max-tokens` or explicit timeout yet; the SDK defaults apply. Set them once the
  QA provider is chosen.
- FTW-80 will put account data (vehicle names) in the system prompt: wrap it in delimiters and tell
  the model it is data, not instructions.
- `conversationId` is at most 64 characters; memory evicts the least recently used conversation.
- In-memory conversation memory is per-instance and lost on restart; bounded to avoid leaks.
  Persistent memory belongs with FTW-80.
- LLM provider cost/latency: gateway rate limit for the `assistant` route is 30 rps.

## 9. Links

- Jira: FTW-78
- Confluence: 4.6 (API contract), 4.2 (routes), ADR-009, ADR-015, ADR-016
- Pull request: <link when opened>
