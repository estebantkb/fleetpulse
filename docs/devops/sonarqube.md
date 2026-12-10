# SonarCloud Setup and Usage

FleetPulse uses SonarCloud for static analysis and test-coverage tracking through the
[SonarQube Analysis workflow](../../.github/workflows/sonar.yml). The workflow is the **quality gate** of the
repository: a failing analysis blocks the merge into `dev`, `test` and `main`.

Both languages are analyzed in the same scan:

- **Java** (Spring services and shared libraries): sources are discovered by the Gradle plugin, coverage comes
  from the JaCoCo XML reports written by `build-logic` (`fleetpulse.java-conventions`).
- **TypeScript** (`frontend/apps/fleet`, `frontend/apps/customer`, `frontend/apps/landing`,
  `frontend/packages/ui`): sources, tests and lcov coverage come from Vitest.

## Trigger Behavior

The `Quality analysis` job runs on:

| Event | Branches |
| --- | --- |
| `push` | `dev`, `test`, `main` |
| `pull_request` (`opened`, `synchronize`, `reopened`) | `dev`, `test`, `main` |

There is no "changed paths" filter: the job always analyzes, so the required check always reports a real
result instead of being skipped. Every push to a long-lived branch refreshes its own baseline in SonarCloud.

The run order is:

1. `pnpm install --frozen-lockfile` and `pnpm turbo run test -- --coverage`, which writes one
   `coverage/lcov.info` per frontend package.
2. `./gradlew build jacocoTestReport sonar`, which compiles and tests the Java modules, writes the JaCoCo XML
   reports and uploads everything (Java + TypeScript) to SonarCloud.

The job passes `-Dsonar.qualitygate.wait=true`, so it fails when the project does not pass its Quality Gate.

## Required Checks

`Quality analysis` is a required status check in the GitHub rulesets of `dev` and `test`. A red analysis
blocks the merge button; `main` only receives pull requests from `test`, which are already gated.

## SonarCloud Configuration

1. The project exists under the `sampedro2002` organization with key `sampedro2002_fleetpulse` (or the values of
   `SONAR_ORGANIZATION` and `SONAR_PROJECT_KEY`).
2. **Automatic Analysis is off** (**Project > Administration > Analysis Method**). If it stays on, CI-based
   analysis is rejected.
3. **Long-lived branches** (**Project > Administration > Branches and Pull Requests**): pattern
   `(main|test|dev)`, so the three branches keep their own baseline. Any other branch is short-lived and is
   treated as a pull request.
4. A token is generated in **My Account > Security** and stored as the `SONAR_TOKEN` secret in GitHub.

### Quality Gate

The project uses the built-in **"Sonar way"** gate:

| Metric | Condition on new code |
| --- | --- |
| Coverage | >= 80% |
| Duplicated lines | <= 3% |
| Maintainability / Reliability / Security ratings | A |
| Security hotspots reviewed | 100% |

The gate measures **new code only**: existing code with low coverage never blocks a pull request, only the
lines the pull request changes.

**The 20-line rule:** when a pull request adds fewer than 20 new lines, SonarCloud ignores the coverage and
duplication conditions. A tiny change can therefore never fail the gate for lack of tests; anything at or above
20 new lines must meet the 80% coverage condition.

Changing the threshold needs a custom quality gate in SonarCloud (Project > Administration > Quality Gate):
the 80% value is the team's decision, not a repository setting.

## GitHub Configuration

Configure the following in the GitHub repository under **Settings > Secrets and variables > Actions**.

### Secrets (**Secrets** tab)

- `SONAR_TOKEN` (required): analysis token generated in SonarCloud.
- `SONAR_HOST_URL` (optional): SonarCloud base URL. Defaults to `https://sonarcloud.io` if unset.

The workflow validates `SONAR_TOKEN` before running Gradle and fails fast if it is empty.

### Variables (**Variables** tab)

- `SONAR_ORGANIZATION` (optional): SonarCloud organization key. Defaults to `sampedro2002` if unset.
- `SONAR_PROJECT_KEY` (optional): SonarCloud project key. Defaults to `sampedro2002_fleetpulse` if unset.

## Where the Settings Live

| Setting | File |
| --- | --- |
| Triggers, steps, Quality Gate wait | `.github/workflows/sonar.yml` |
| Java sources and JaCoCo XML reports | `build-logic/src/main/kotlin/fleetpulse.java-conventions.gradle.kts` |
| Frontend sources, tests, exclusions and lcov paths | `build.gradle.kts` (root, `sonar { properties { ... } }`) |
| Frontend coverage reporters and `coverage/` directory | `vite.config.ts` / `vitest.config.ts` of each frontend package |
| SonarQube plugin and scanner versions | `gradle/libs.versions.toml` |

## Running Locally

Run the frontend coverage and the Gradle analysis in the same order as CI. `coverage/` and `build/` are
git-ignored, so nothing from an analysis is committed.

### PowerShell

```powershell
pnpm install
pnpm turbo run test '--' --coverage        # quote '--': Windows PowerShell 5.1 drops a bare '--' before native commands
$env:SONAR_TOKEN = "your-sonar-token"
$env:SONAR_HOST_URL = "https://sonarcloud.io"
.\gradlew build jacocoTestReport sonar "-Dsonar.projectKey=sampedro2002_fleetpulse" "-Dsonar.organization=sampedro2002"   # quotes are required in PowerShell
```

### Bash

```bash
pnpm install
pnpm turbo run test -- --coverage          # writes frontend/**/coverage/lcov.info
export SONAR_TOKEN="your-sonar-token"
export SONAR_HOST_URL="https://sonarcloud.io"
./gradlew build jacocoTestReport sonar -Dsonar.projectKey=sampedro2002_fleetpulse -Dsonar.organization=sampedro2002
```

`build` compiles the Java modules and runs their tests; `jacocoTestReport` writes the XML report in each tested
module's `build/reports/jacoco/test/` directory. A full run needs both the frontend `coverage/lcov.info` files
and the JaCoCo XML files, otherwise SonarCloud reports zero coverage for that language.

`pnpm turbo run test` without `-- --coverage` still works and stays fast for day-to-day development.

## Troubleshooting

- **`SONAR_TOKEN secret is not set`**: add the secret, or the workflow aborts before Gradle.
- **"You are not authorized to run analysis"**: Automatic Analysis is still enabled in SonarCloud.
- **TypeScript coverage is 0%**: `coverage/lcov.info` is missing for a package, meaning its `test` script was not
  run with `--coverage` or the `@vitest/coverage-v8` provider is not installed in that package.
- **`dev` shows as a short-lived branch**: the long-lived branch pattern in SonarCloud does not include `dev`.
