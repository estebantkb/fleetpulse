plugins {
    alias(libs.plugins.sonarqube)
}

// Frontend sources and coverage for SonarCloud (FTW-131).
//
// The Java modules keep their own properties: the plugin still discovers every
// subproject of settings.gradle.kts and imports the JaCoCo XML reports written by
// build-logic (fleetpulse.java-conventions). This block only adds the TypeScript
// side, whose lcov files come from `pnpm turbo run test -- --coverage` (Vitest, v8).
val frontendApps = listOf(
    "frontend/apps/fleet",
    "frontend/apps/customer",
    "frontend/apps/landing",
)
val frontendLibs = listOf("frontend/packages/ui")

sonar {
    properties {
        property(
            "sonar.sources",
            (frontendApps + frontendLibs).joinToString(",") { "$it/src" },
        )
        property(
            "sonar.tests",
            ((frontendApps + frontendLibs).map { "$it/src" } + "frontend/apps/landing/tests")
                .joinToString(","),
        )
        property(
            "sonar.test.inclusions",
            listOf("**/*.test.ts", "**/*.test.tsx", "**/*.spec.ts", "**/*.spec.tsx").joinToString(","),
        )
        property(
            "sonar.exclusions",
            listOf(
                "**/*.test.ts",
                "**/*.test.tsx",
                "**/*.spec.ts",
                "**/*.spec.tsx",
                "**/*.d.ts",
                "**/node_modules/**",
                "**/dist/**",
                "**/src-tauri/**",
                "**/docs/spikes/**",
            ).joinToString(","),
        )
        property(
            "sonar.javascript.lcov.reportPaths",
            (frontendApps + frontendLibs).joinToString(",") { "$it/coverage/lcov.info" },
        )
    }
}
