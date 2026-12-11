plugins {
    id("fleetpulse.spring-service")
    alias(libs.plugins.openapi.generator)
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    runtimeOnly("org.postgresql:postgresql")
    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    // FTW-57: hexagonal layer rules; the JPA API is only for the broken-on-purpose fixture.
    testImplementation(libs.archunit.junit5)
    testImplementation("jakarta.persistence:jakarta.persistence-api")
    // FTW-55: integration tests against real databases in Docker (skipped without Docker).
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("com.h2database:h2")
}

// FTW-55: the Testcontainers PostgreSQL starts with the real schema of infra/db/postgres.
tasks.test {
    val schema = rootDir.resolve("../infra/db/postgres/schema.sql")
    inputs.file(schema).withPropertyName("postgresSchema")
    systemProperty("fleetpulse.schema-sql", schema.absolutePath)
}

openApiGenerate {
    generatorName.set("spring")
    inputSpec.set("$rootDir/../packages/api-contract/openapi.yaml")
    outputDir.set(layout.buildDirectory.dir("generated/openapi"))
    apiPackage.set("com.fleetpulse.coreapi.adapters.in.web.api")
    modelPackage.set("com.fleetpulse.coreapi.adapters.in.web.api.model")
    configOptions.set(
        mapOf(
            "interfaceOnly" to "true",
            "useSpringBoot3" to "true",
            "useTags" to "true",
            "skipDefaultInterface" to "true",
            "openApiNullable" to "false",
            "documentationProvider" to "none",
        )
    )
}

sourceSets.main {
    java.srcDir(layout.buildDirectory.dir("generated/openapi/src/main/java"))
}

tasks.named("compileJava") {
    dependsOn("openApiGenerate")
}
