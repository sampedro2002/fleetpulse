# One image recipe for every Spring service, built from the repo root:
#   docker build -f backend/Dockerfile --build-arg SERVICE=core-api .
FROM docker.io/library/eclipse-temurin:21-jdk-jammy AS builder
ARG SERVICE
WORKDIR /workspace
# core-api generates its controller interfaces from the shared OpenAPI contract.
COPY packages/api-contract packages/api-contract
COPY backend backend
WORKDIR /workspace/backend
RUN chmod +x gradlew && ./gradlew --no-daemon :services:${SERVICE}:bootJar

FROM docker.io/library/eclipse-temurin:21-jre-jammy
ARG SERVICE
WORKDIR /app
RUN groupadd --system fleetpulse \
    && useradd --system --gid fleetpulse --home-dir /app --shell /usr/sbin/nologin fleetpulse
# The *-SNAPSHOT.jar glob picks the Boot fat jar and skips the -plain.jar.
COPY --from=builder /workspace/backend/services/${SERVICE}/build/libs/*-SNAPSHOT.jar app.jar
USER fleetpulse
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
