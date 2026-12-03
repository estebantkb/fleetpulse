# FleetPulse Postman Workspace

Shared Postman collection (`v2.1`) and environments for testing the FleetPulse REST API in **Local**, **QA**, and **PROD**.

**Shared Postman workspace:** `https://www.postman.com/<workspace-placeholder>` *(replace with the team's Postman workspace URL once created)*.

## Files

| File | Purpose |
| --- | --- |
| [`fleetpulse.postman_collection.json`](fleetpulse.postman_collection.json) | Collection with `Public`, `Vehicles`, and `Local token` folders |
| [`environments/local.postman_environment.json`](environments/local.postman_environment.json) | Local Docker Compose / API Gateway URLs and `fleetpulse-local-cli` |
| [`environments/qa.postman_environment.json`](environments/qa.postman_environment.json) | QA environment (`qa.<domain>`) |
| [`environments/prod.postman_environment.json`](environments/prod.postman_environment.json) | Production environment (`<domain>`) |

## Import and share the workspace

1. Open Postman and create or open the team's shared workspace.
2. Click **Import** and select:
   - `tests/postman/fleetpulse.postman_collection.json`
   - `tests/postman/environments/local.postman_environment.json`
   - `tests/postman/environments/qa.postman_environment.json`
   - `tests/postman/environments/prod.postman_environment.json`
3. In the **QA** and **PROD** environments, set `domain` (current value) to the real environment domain.
4. Share the workspace with the team (**Workspace Settings -> Invite**).

## Authenticate in QA and PROD ("Get New Access Token")

QA and PROD use collection-level OAuth 2.0 **Authorization Code (With PKCE, S256)** via the public Keycloak client `fleetpulse-postman` (one-time manual setup documented in [`docs/devops/keycloak.md`](../../docs/devops/keycloak.md)).

1. Select the **FleetPulse - QA** or **FleetPulse - PROD** environment in the top-right dropdown.
2. Open the **FleetPulse API** collection and go to the **Authorization** tab.
3. Click **Get New Access Token**.
4. Complete the Keycloak login in the browser (`https://oauth.pstmn.io/v1/browser-callback` or `https://oauth.pstmn.io/v1/callback`).
5. Click **Use Token** when Postman receives the access token.
6. Run requests in the **Vehicles** folder (`GET {{apiBaseUrl}}/v1/vehicles`).

## Run with Newman (local)

Ensure the local stack is running (Keycloak, API Gateway on `:8081`, Core API, and the `fleetpulse-local-cli` client + demo user described in the root [README](../../README.md)).

Run the **Public** folder:

```bash
pnpm dlx newman run tests/postman/fleetpulse.postman_collection.json \
  -e tests/postman/environments/local.postman_environment.json \
  --folder "Public"
```

Run the **Local token** folder (pass local credentials via `--env-var`, never commit them):

```bash
pnpm dlx newman run tests/postman/fleetpulse.postman_collection.json \
  -e tests/postman/environments/local.postman_environment.json \
  --folder "Local token" \
  --env-var "username=<demo-user>" \
  --env-var "password=<demo-password>"
```

## Exporting safely (no secrets)

- Never commit tokens, passwords, or current values to Git.
- Before exporting the collection or an environment from Postman:
  1. Clear any **Current Value** for `accessToken`, `username`, and `password` (keep **Initial Value** empty `""`).
  2. Export **Initial values only** (or verify the diff shows `"value": ""` for all secret/token fields).
- Verify with the secret scan before committing:

```bash
rg -i '"(password|accessToken|client_secret)"[^}]*"value": *"[^"]' tests/postman
```
