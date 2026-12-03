# SonarCloud Setup and Usage

FleetPulse uses SonarCloud for static code analysis via the [SonarQube Analysis workflow](../../.github/workflows/sonar.yml).

## Trigger Behavior

The workflow runs only on pushes and pull requests targeting the `test` branch (`opened`, `synchronize`, `reopened`).

## GitHub Configuration

Configure the following in the GitHub repository under **Settings > Secrets and variables > Actions**:

### Secrets (**Secrets** tab)

- `SONAR_TOKEN` (required): Analysis token generated in SonarCloud.
- `SONAR_HOST_URL` (optional): SonarCloud base URL. Defaults to `https://sonarcloud.io` if unset.

The workflow validates `SONAR_TOKEN` before running Gradle and fails fast if it is empty.

### Variables (**Variables** tab)

- `SONAR_ORGANIZATION` (optional): SonarCloud organization key. Defaults to `sampedro2002` if unset.
- `SONAR_PROJECT_KEY` (optional): SonarCloud project key. Defaults to `sampedro2002_fleetpulse` if unset.

## SonarCloud Configuration

1. Ensure the project exists under the `sampedro2002` organization in SonarCloud with key `sampedro2002_fleetpulse` (or the values of `SONAR_ORGANIZATION` and `SONAR_PROJECT_KEY`).
2. **IMPORTANT:** Turn off **Automatic Analysis** in SonarCloud under **Project > Administration > Analysis Method**. If Automatic Analysis remains enabled, CI-based Gradle analysis will fail.
3. Generate a token in SonarCloud under **My Account > Security > Generate Tokens**.
4. Store that token as the `SONAR_TOKEN` secret in GitHub.

## Quality Gate

The workflow passes `-Dsonar.qualitygate.wait=true` to Gradle, which polls SonarCloud for the analysis result and fails the CI job if the project does not pass its Quality Gate.

## Running Locally

Set `SONAR_TOKEN` and `SONAR_HOST_URL` in your environment, then run the Gradle `build` and `sonar` tasks. Running `build` first ensures compiled classes and test results exist for the Java analyzer so `sonar.java.binaries` is not empty.

### PowerShell

```powershell
$env:SONAR_TOKEN = "your-sonar-token"
$env:SONAR_HOST_URL = "https://sonarcloud.io"
.\gradlew build sonar "-Dsonar.projectKey=sampedro2002_fleetpulse" "-Dsonar.organization=sampedro2002"   # quotes are required in PowerShell
```

### Bash

```bash
export SONAR_TOKEN="your-sonar-token"
export SONAR_HOST_URL="https://sonarcloud.io"
./gradlew build sonar -Dsonar.projectKey=sampedro2002_fleetpulse -Dsonar.organization=sampedro2002
```
