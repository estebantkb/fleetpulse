import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    id("org.springframework.boot") version "4.1.3" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
    id("org.sonarqube") version "7.6.0.18749"
}

// Single source of the release version (Semantic Versioning, MAJOR.MINOR.PATCH).
// Release images are tagged with this value by .github/workflows/deploy.yml;
// local and CI jars keep the -SNAPSHOT suffix the Dockerfiles copy.
val releaseVersion = rootProject.file("VERSION").readText().trim()
require(Regex("""^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$""").matches(releaseVersion)) {
    "VERSION must be MAJOR.MINOR.PATCH, found '$releaseVersion'"
}

subprojects {
    group = "com.fleetpulse"
    version = "$releaseVersion-SNAPSHOT"

    repositories {
        mavenCentral()
    }

    plugins.withId("java") {
        apply(plugin = "jacoco")

        configure<JavaPluginExtension> {
            toolchain {
                languageVersion.set(JavaLanguageVersion.of(21))
            }
        }

        tasks.named<JacocoReport>("jacocoTestReport") {
            dependsOn(tasks.named("test"))
            reports.xml.required.set(true)
        }
    }

    plugins.withId("io.spring.dependency-management") {
        configure<DependencyManagementExtension> {
            imports {
                mavenBom(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES)
            }
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
