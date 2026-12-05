import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    java
    jacoco
}

// Single source of the release version (Semantic Versioning, MAJOR.MINOR.PATCH).
// Release images are tagged with this value by .github/workflows/deploy.yml;
// local and CI jars keep the -SNAPSHOT suffix the Dockerfiles copy.
val releaseVersion = rootProject.file("VERSION").readText().trim()
require(Regex("""^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$""").matches(releaseVersion)) {
    "VERSION must be MAJOR.MINOR.PATCH, found '$releaseVersion'"
}

group = "com.fleetpulse"
version = "$releaseVersion-SNAPSHOT"

repositories {
    mavenCentral()
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val javaVersion = libs.findVersion("java").get().requiredVersion.toInt()

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.named<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.named("test"))
    reports.xml.required.set(true)
}
