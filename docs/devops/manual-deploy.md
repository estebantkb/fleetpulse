# Manual Deployment Runbook (QA and PROD)

This runbook covers the manual Docker Hub build, QA deployment, PROD promotion (re-tag without rebuild), rollback, Keycloak redirect setup, and local full-stack run (FTW-47).

> For automated CI/CD workflows, see [CI/CD](ci-cd.md).
> Manual and CI releases use the same images and tags ([FTW-125](../specs/FTW-125.md)): `docker.io/bnsampedro/fleetpulsebackend` and `docker.io/bnsampedro/fleetpulsefrontend`, tagged `<service>-<sha>` and `<service>-qa` in QA, `<service>-<VERSION>` and `<service>-prod` in PROD. A merge to `test` already publishes the QA tags through `deploy.yml`; build by hand only when that run failed.

---

## 1. Prerequisites

1. **Docker Hub access token** (never commit tokens or `.env` files to git):
   ```bash
   podman login docker.io
   ```
   Use your own Docker ID and paste your personal access token at the password prompt. Your Docker ID needs push access to `bnsampedro/fleetpulsebackend` and `bnsampedro/fleetpulsefrontend`. If you use Docker locally, use `docker login --username YOUR_DOCKER_ID`.
2. **SSH access** to the QA and PROD EC2 instances (`ssh -i ~/.ssh/<key>.pem ec2-user@<host>`).
3. **Host environment file** at `~/fleetpulse/infra/.env` on each EC2 instance (created from `infra/.env.example` with real environment values, `chmod 600 ~/fleetpulse/infra/.env`).

---

## 2. Build and Push QA Images

Run from the repository root on the `test` branch after merging approved PRs.
Before building, check that the checkout is clean and points to the reviewed commit on `origin/test`.

```bash
set -e
git fetch origin test
test "$(git branch --show-current)" = test
test "$(git rev-parse HEAD)" = "$(git rev-parse origin/test)"
test -z "$(git status --porcelain)"

SHA=$(git rev-parse HEAD)

publish() {  # publish <repository> <service> <Dockerfile>
  podman build -f "$3" -t "docker.io/bnsampedro/$1:$2-$SHA" -t "docker.io/bnsampedro/$1:$2-qa" .
  podman push "docker.io/bnsampedro/$1:$2-$SHA"
  podman push "docker.io/bnsampedro/$1:$2-qa"
}
publish fleetpulsefrontend fleet-app frontend/apps/fleet/Dockerfile
publish fleetpulsebackend core-api backend/services/core-api/Dockerfile
publish fleetpulsebackend api-gateway backend/services/api-gateway/Dockerfile
```

Run the block in a Bash script or subshell so a failed check stops the release.
If the EC2 architecture differs from the build machine, build for the target
architecture with a compatible builder. In Docker Hub, record the three QA tags
and their digests before connecting to EC2.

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
FLEET_APP_IMAGE=docker.io/bnsampedro/fleetpulsefrontend:fleet-app-<sha>
CORE_API_IMAGE=docker.io/bnsampedro/fleetpulsebackend:core-api-<sha>
API_GATEWAY_IMAGE=docker.io/bnsampedro/fleetpulsebackend:api-gateway-<sha>
```

For the Sprint 2 vehicle-list demo, pull and start the required services. Compose starts their declared dependencies, including the databases and Keycloak. A full-stack pull also requires published images for services outside this demo.

```bash
docker compose --env-file infra/.env -f infra/compose.qa.yaml pull fleet-app core-api api-gateway
docker compose --env-file infra/.env -f infra/compose.qa.yaml up -d fleet-app core-api api-gateway caddy
docker compose --env-file infra/.env -f infra/compose.qa.yaml ps fleet-app core-api api-gateway caddy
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
   Open `https://<host>/app/` in a browser, sign in via Keycloak, and verify you are redirected back to `/app/callback` and authenticated. Confirm that Fleet displays the demo vehicles after login.

---

## 5. Promote QA to PROD (Re-tag, No Rebuild)

A merge to `main` does this through `deploy.yml`. By hand, once QA validation passes,
re-tag each QA image without rebuilding, so PROD gets the same digest. Bump `VERSION`
first: a release tag is never overwritten.

```bash
VERSION=$(cat VERSION)
for image in fleetpulsefrontend:fleet-app fleetpulsebackend:core-api fleetpulsebackend:api-gateway; do
  docker buildx imagetools create -t "docker.io/bnsampedro/$image-prod" \
    -t "docker.io/bnsampedro/$image-$VERSION" "docker.io/bnsampedro/$image-qa"
done
```

Connect to the PROD host, use the reviewed Compose configuration for the release, and
update its `.env` with the `<service>-<VERSION>` tags.
Run the equivalent pull, up and ps commands with `infra/compose.prod.yaml`.
Run step 4 against the PROD hostname and record the tags and digests.

---

## 6. Roll Back

Set the previous fixed tags (`<service>-<sha>` in QA, `<service>-<VERSION>` in PROD) in `~/fleetpulse/infra/.env` on the affected host. Set `DEPLOY_ENV` to `qa` on QA or `prod` on PROD, then pull and recreate the affected services:

```bash
DEPLOY_ENV=qa  # Use prod on the production host.
docker compose --env-file infra/.env -f "infra/compose.${DEPLOY_ENV}.yaml" pull fleet-app core-api api-gateway
docker compose --env-file infra/.env -f "infra/compose.${DEPLOY_ENV}.yaml" up -d fleet-app core-api api-gateway
```

Repeat the validation in step 4 against the affected hostname.

### Deployed-Tags Log

Record every QA and PROD deployment here so rollbacks have a verified target tag:

| Date (UTC) | Environment | Service(s) | Tag and digest | Operator | Notes |
| --- | --- | --- | --- | --- | --- |
| _YYYY-MM-DD_ | QA / PROD | `fleet-app`, `core-api`, `api-gateway` | `<service>-<sha>` or `<service>-<VERSION>` / digest | _name_ | _initial deploy / rollback_ |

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

1. **Create `infra/.env`:**
   ```bash
   cp infra/.env.example infra/.env
   ```
2. **Start the infrastructure for the vehicle-list flow:**
   ```bash
   docker compose --env-file infra/.env -f infra/compose.yaml up -d postgres mongodb redis keycloak
   ```
3. **Start Core API** on port 8083 using the [local vehicle-list walkthrough](../../README.md#run-the-vehicle-list-locally). In a separate terminal, start the gateway on port 8081 and point it at Core API. These commands use the default local infrastructure ports.
   ```bash
   SERVER_PORT=8081 CORE_API_URI=http://localhost:8083 \
     KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/fleetpulse \
     ./gradlew :backend:services:api-gateway:bootRun
   ```
4. **Check the callback in an existing local realm.** In the local Keycloak Admin
   Console, open `fleetpulse` → **Clients** → `fleetpulse-web` and add
   `http://localhost:5173/app/callback` to **Valid redirect URIs** if it is missing.
   Keycloak skips the import for an existing realm, so it may still have the
   previous `/callback` URI.
5. **Start Fleet web:**
   ```bash
   pnpm install
   # The fleet app imports @fleetpulse/ui from its dist/ folder, which a fresh clone does not have.
   pnpm --filter @fleetpulse/ui build
   VITE_API_BASE_URL=http://localhost:8081/api VITE_KEYCLOAK_URL=http://localhost:8080 \
     pnpm --filter @fleetpulse/fleet dev --strictPort --port 5173
   ```
   Open `http://localhost:5173/app/` and sign in with the demo user from the
   vehicle-list walkthrough.
