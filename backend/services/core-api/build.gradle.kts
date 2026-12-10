plugins {
    id("fleetpulse.spring-service")
}

// Spring Boot 4.1.3 manages the MongoDB driver at 5.8.1, which has CVE-2026-129932 (CVSS 9.1,
// DNS seedlist check bypass) and six lower ones, all fixed by 5.15.0 (FTW-101, Dependency-Check).
// Remove this override once the Boot BOM ships a MongoDB driver >= 5.15.0.
extra["mongodb.version"] = "5.15.0"

dependencies {
    implementation(project(":backend:libs:web-security"))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-data-mongodb")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    // FTW-60: STOMP over WebSocket for live positions (Confluence 4.7)
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.security:spring-security-test")
    // FTW-57: hexagonal layer rules (architecture/HexagonalArchitectureTest)
    testImplementation(libs.archunit.junit5)
    // FTW-55: integration tests against real PostgreSQL, MongoDB and Redis in Docker.
    // Versions come from the Spring Boot BOM (Testcontainers 2.x), like the starters above.
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-mongodb")
    testRuntimeOnly("com.h2database:h2")
}

// FTW-55: the Testcontainers PostgreSQL starts with the real schema of infra/db/postgres.
val postgresSchema = rootProject.file("infra/db/postgres/schema.sql")

tasks.test {
    inputs.file(postgresSchema).withPropertyName("postgresSchema")
    val realm = rootProject.file("infra/keycloak/realm-fleetpulse.json")
    inputs.file(realm).withPropertyName("fleetpulseRealm")
    systemProperty("fleetpulse.realm-file", realm.absolutePath)
    systemProperty("fleetpulse.schema-sql", postgresSchema.absolutePath)
    // FTW-60: most tests have no Redis, so the Redis channel subscription is off; the WebSocket
    // integration test turns it on with its own Redis container.
    systemProperty("fleetpulse.websocket.redis-forwarding", "false")
}

// FTW-55: the build fails when line coverage of the domain and the use cases is under 70 %.
// Adapters are left out of the rule: they are covered by the integration tests, which are
// skipped on a machine without Docker.
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    classDirectories.setFrom(sourceSets.main.get().output.classesDirs.asFileTree.matching {
        include("com/fleetpulse/coreapi/domain/**", "com/fleetpulse/coreapi/application/**")
    })
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.70".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}
