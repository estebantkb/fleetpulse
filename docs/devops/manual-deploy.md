# Manual Deployment Runbook (QA and PROD)

This runbook covers the manual Docker Hub build, QA deployment, PROD promotion (re-tag without rebuild), rollback, Keycloak redirect setup, and local full-stack run (FTW-47).

> For automated CI/CD workflows, see [CI/CD](ci-cd.md).
> Manual deploys use `qa-<sha>` and `prod-<sha>` tags; CI uses `<full-sha>` and `qa` / `prod`.

---

## 1. Prerequisites

1. **Docker Hub access token** (never commit tokens or `.env` files to git):
   ```bash
   export DOCKERHUB_USER=<your-dockerhub-username>
   docker login -u "$DOCKERHUB_USER"
   ```
   Paste your Docker Hub access token when prompted for the password.
2. **SSH access** to the QA and PROD EC2 instances (`ssh -i ~/.ssh/<key>.pem ec2-user@<host>`).
3. **Host environment file** at `~/fleetpulse/.env` on each EC2 instance (created from `.env.example` with real environment values, `chmod 600 ~/fleetpulse/.env`).

---

## 2. Build and Push QA Images

Run from the repository root on the `test` branch after merging approved PRs:

```bash
export DOCKERHUB_USER=<your-dockerhub-username>
export SHA=$(git rev-parse --short HEAD)

# Fleet web app
docker buildx build -f apps/fleet/Dockerfile \
  -t "$DOCKERHUB_USER/fleetpulse-fleet-app:qa-$SHA" \
  --push .

# Core API
docker buildx build -f backend/core-api/Dockerfile \
  -t "$DOCKERHUB_USER/fleetpulse-core-api:qa-$SHA" \
  --push .

# API Gateway
docker buildx build -f backend/api-gateway/Dockerfile \
  -t "$DOCKERHUB_USER/fleetpulse-api-gateway:qa-$SHA" \
  --push .
```

If `gps-gateway` or `assistant` changed, use the same pattern with `backend/gps-gateway/Dockerfile` and `backend/assistant/Dockerfile`.

---

## 3. Deploy to QA

SSH into the QA host, pull the latest compose/Caddy config, update the image tags in `~/fleetpulse/.env`, and restart the stack:

```bash
ssh -i ~/.ssh/<key>.pem ec2-user@<QA_HOST>
cd ~/fleetpulse
git fetch --prune origin && git pull --ff-only
```

Update `~/fleetpulse/.env` with the QA image tags built in step 2:

```dotenv
FLEET_APP_IMAGE=<dockerhub-user>/fleetpulse-fleet-app:qa-<sha>
CORE_API_IMAGE=<dockerhub-user>/fleetpulse-core-api:qa-<sha>
API_GATEWAY_IMAGE=<dockerhub-user>/fleetpulse-api-gateway:qa-<sha>
```

Pull and start the containers:

```bash
docker compose --env-file .env -f infra/compose.qa.yaml pull
docker compose --env-file .env -f infra/compose.qa.yaml up -d --remove-orphans
```

---

## 4. Validate Deployment

Replace `<host>` with the QA (or PROD) hostname:

1. **Ingress health:**
   ```bash
   curl -fsS https://<host>/healthz
   ```
   Expected: `ok` (HTTP 200).
2. **Fleet SPA:**
   ```bash
   curl -fsSI https://<host>/app/
   ```
   Expected: HTTP 200 with `Cache-Control: no-store`.
3. **Runtime config:**
   ```bash
   curl -fsS https://<host>/app/config.json
   ```
   Expected: JSON containing `apiBaseUrl`, `keycloakUrl`, `keycloakRealm`, and `keycloakClientId`.
4. **API Gateway auth enforcement:**
   ```bash
   curl -i https://<host>/api/v1/vehicles
   ```
   Expected: HTTP `401 Unauthorized` without a bearer token.
5. **Login round trip:**
   Open `https://<host>/app/` in a browser, sign in via Keycloak, and verify you are redirected back to `/app/callback` and authenticated.

---

## 5. Promote QA to PROD (Re-tag, No Rebuild)

Once QA validation passes, promote the exact QA image digests to `prod-<sha>` without rebuilding:

```bash
export DOCKERHUB_USER=<your-dockerhub-username>
export SHA=<qa-sha>

docker buildx imagetools create \
  -t "$DOCKERHUB_USER/fleetpulse-fleet-app:prod-$SHA" \
  "$DOCKERHUB_USER/fleetpulse-fleet-app:qa-$SHA"

docker buildx imagetools create \
  -t "$DOCKERHUB_USER/fleetpulse-core-api:prod-$SHA" \
  "$DOCKERHUB_USER/fleetpulse-core-api:qa-$SHA"

docker buildx imagetools create \
  -t "$DOCKERHUB_USER/fleetpulse-api-gateway:prod-$SHA" \
  "$DOCKERHUB_USER/fleetpulse-api-gateway:qa-$SHA"
```

Verify both tags share the same digest with `docker buildx imagetools inspect "$DOCKERHUB_USER/fleetpulse-fleet-app:prod-$SHA"`.

Then repeat step 3 on the PROD host using `prod-<sha>` in `~/fleetpulse/.env` and `infra/compose.prod.yaml`:

```bash
ssh -i ~/.ssh/<key>.pem ec2-user@<PROD_HOST>
cd ~/fleetpulse
git fetch --prune origin && git pull --ff-only
# Update *_IMAGE=...:prod-<sha> in .env
docker compose --env-file .env -f infra/compose.prod.yaml pull
docker compose --env-file .env -f infra/compose.prod.yaml up -d --remove-orphans
```

Run step 4 against the PROD hostname.

---

## 6. Roll Back

To roll back PROD (or QA), set the previous known-good `prod-<sha>` (or `qa-<sha>`) tags in `~/fleetpulse/.env` and run:

```bash
docker compose --env-file .env -f infra/compose.prod.yaml up -d
```

### Deployed-Tags Log

Record every QA and PROD deployment here so rollbacks have a verified target tag:

| Date (UTC) | Environment | Service(s) | Tag | Operator | Notes |
| --- | --- | --- | --- | --- | --- |
| _YYYY-MM-DD_ | QA / PROD | `fleet-app`, `core-api`, `api-gateway` | `qa-<sha>` / `prod-<sha>` | _name_ | _initial deploy / rollback_ |

---

## 7. Keycloak Redirect URI Setup

Keycloak `--import-realm` skips importing if the `fleetpulse` realm already exists in the database.

Add the callback redirect URI once in the Keycloak Admin Console for **QA** and for **PROD**:

1. Open the Keycloak Admin Console for the target environment.
2. Select realm **`fleetpulse`** -> **Clients** -> **`fleetpulse-web`**.
3. Under **Valid redirect URIs**, add:
   ```text
   https://<host>/app/callback
   ```
4. Save the client configuration.

---

## 8. Local Full-Stack Run

Every team member can start the backend infrastructure and frontend locally:

1. **Create `.env`:**
   ```bash
   cp .env.example .env
   ```
2. **Start local infrastructure (Postgres, MongoDB, Redis, Keycloak, DynamoDB Local):**
   ```bash
   docker compose --env-file .env -f infra/compose.yaml up -d
   ```
3. **Start backend services** (in separate terminals):
   ```bash
   ./gradlew :backend:core-api:bootRun
   ./gradlew :backend:api-gateway:bootRun
   ```
4. **Start the frontend apps:**
   ```bash
   pnpm install
   pnpm --filter @fleetpulse/fleet dev
   ```
