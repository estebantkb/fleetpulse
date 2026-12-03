# apps/fleet – FleetPulse fleet app (web, desktop and Android)

The fleet app shows the Keycloak login and the vehicle list (FTW-46). The same React code runs:

| Platform | How it is built | Where it runs |
| --- | --- | --- |
| Web | `pnpm build` (Vite, base `/app/`) | Docker image `fleet-app` behind Caddy at `https://<host>/app/` (FTW-47) |
| Windows desktop | `pnpm desktop:qa` / `pnpm desktop:prod` (Tauri 2) | `.exe` and `.msi` installers |
| Android | `pnpm android:qa` / `pnpm android:prod` (Tauri 2) | debug `.apk` |

## What FTW-89 added

- `src-tauri/`: Tauri 2 project (Rust crate, window and bundle config, icons, capabilities).
- `src-tauri/tauri.conf.json` builds the **QA** variant. `src-tauri/tauri.prod.conf.json` is the overlay for **PROD**.
- `src-tauri/gen/android/`: Android project made by `pnpm tauri android init`.
- Build variables per variant: `.env.qa.example` and `.env.prod.example` (copy to `*.local`, never commit the `*.local` files).
- `vite.config.ts`: base `/` when the Tauri CLI runs Vite, `/app/` for the web image.
- Login with the Keycloak public client `fleetpulse-app`. Inside Tauri the app origin is `http://tauri.localhost` (Windows and Android), so the redirect URI is `http://tauri.localhost/callback`.
- The Tauri origins were added to `fleetpulse-app` in `infra/keycloak/realm-fleetpulse.json` and to `CORS_ALLOWED_ORIGINS` in `infra/compose.qa.yaml` and `infra/compose.prod.yaml`.

## Scripts

| Script | What it does |
| --- | --- |
| `pnpm dev` | Web app with hot reload at `http://localhost:5173/app/` |
| `pnpm test` | Unit tests (Vitest) |
| `pnpm desktop:dev` | Desktop window with hot reload (Vite on port 1420, QA variables) |
| `pnpm desktop:qa` / `pnpm desktop:prod` | Windows installers in `src-tauri/target/release/bundle/` |
| `pnpm android:qa` / `pnpm android:prod` | Android debug APK in `src-tauri/gen/android/app/build/outputs/apk/universal/debug/` |

## Quick start (desktop)

```powershell
pnpm install
pnpm --filter @fleetpulse/ui build
cd apps/fleet
Copy-Item .env.qa.example .env.qa.local   # then put the API and Keycloak URLs
pnpm desktop:dev
```

Prerequisites (Rust, C++ Build Tools, Android Studio with SDK and NDK), the Android steps,
signing, delivery and the server setup are in [docs/devops/tauri.md](../../docs/devops/tauri.md).
The spec is [specs/FTW-89.md](../../specs/FTW-89.md).

## Testing against the local stack

Point `.env.qa.local` to the local stack (`http://localhost:8083/api`, `http://localhost:8080`,
client `fleetpulse-app`) and start core-api with
`CORS_ALLOWED_ORIGINS=http://localhost:5173,http://tauri.localhost,http://localhost:1420`.
For the Android emulator, forward the ports to the computer:

```powershell
adb reverse tcp:8080 tcp:8080
adb reverse tcp:8083 tcp:8083
```

## Delivery

Installers and APKs are attached to a GitHub Release. They are never committed. No signing
key is stored in the repository.
