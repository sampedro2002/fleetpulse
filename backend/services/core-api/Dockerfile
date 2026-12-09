# Multi-stage build for FleetPulse backend services (FTW-42).
# One Dockerfile per service under backend/services/<service>/Dockerfile; the deploy
# workflow discovers them automatically.
#
# Stage 1 builds the fat jar with the Gradle wrapper, stage 2 runs it on a
# JRE as an unprivileged user.

FROM docker.io/library/eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /workspace

# Wrapper + build files first so this layer is cached until a build script or
# a dependency changes. The whole `backend/` tree is needed because
# settings.gradle.kts declares every service as a project.
COPY gradlew gradlew.bat settings.gradle.kts build.gradle.kts VERSION ./
COPY gradle ./gradle
COPY build-logic ./build-logic
COPY backend ./backend

RUN chmod +x gradlew \
    && ./gradlew --no-daemon :backend:services:core-api:bootJar -x test

FROM docker.io/library/eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

# Unprivileged user; the container must not run as root.
RUN groupadd --system fleetpulse \
    && useradd --system --gid fleetpulse --home-dir /app --shell /usr/sbin/nologin fleetpulse

# `*-SNAPSHOT.jar` matches the Boot fat jar and skips the `-plain.jar`.
COPY --from=builder /workspace/backend/services/core-api/build/libs/*-SNAPSHOT.jar /app/app.jar

USER fleetpulse
# Confluence 4.2 puts core-api on 8081 inside the compose network; override
# with SERVER_PORT when the compose file says otherwise.
EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
