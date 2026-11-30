plugins {
    java
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

// Spring Cloud train for Spring Boot 4.1.x: 2025.1.x is built against Boot 4.0/4.1
// (Spring Framework 7.0.x). 2026.0.x targets Boot 4.2 (Framework 7.1) and would be
// ahead of the Boot version declared in the root build.gradle.kts.
// The BOM must be declared here: the root build only imports the Spring Boot BOM.
configure<io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension> {
    imports {
        mavenBom("org.springframework.cloud:spring-cloud-dependencies:2025.1.5")
    }
}

dependencies {
    // Reactive gateway (WebFlux). Replaces spring-boot-starter-webmvc.
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webflux")

    // JWT resource server: validates the Keycloak token before proxying.
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")

    // RequestRateLimiter over Redis (rate limiting per 5.3).
    implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")

    // /actuator/health as the public health route.
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation("org.springframework.security:spring-security-test")
}
