package com.fleetpulse.coreapi.support;

import java.nio.file.Files;
import java.nio.file.Path;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * FTW-55: real databases for integration tests (Testcontainers).
 *
 * <p>The images are the same as in infra/compose.yaml, so a query that passes here also runs in
 * QA and PROD. PostgreSQL starts with the real schema (infra/db/postgres/schema.sql), mounted in
 * docker-entrypoint-initdb.d exactly like docker compose does.
 */
public final class FleetPulseContainers {

    /** Same image as the postgres service in infra/compose.yaml (PostgreSQL 16 + pgvector). */
    public static final DockerImageName POSTGRES_IMAGE = DockerImageName
            .parse("pgvector/pgvector:0.8.7-pg16")
            .asCompatibleSubstituteFor("postgres");

    private FleetPulseContainers() {
    }

    public static PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(POSTGRES_IMAGE)
                .withDatabaseName("fleetpulse")
                .withCopyFileToContainer(
                        MountableFile.forHostPath(schemaSql()),
                        "/docker-entrypoint-initdb.d/10-schema.sql");
    }

    /**
     * Gradle passes the absolute path in the system property fleetpulse.schema-sql (see
     * core-api/build.gradle.kts). The fallback is the path from backend/services/core-api, which is
     * the working directory when an IDE runs the test.
     */
    static Path schemaSql() {
        String configured = System.getProperty("fleetpulse.schema-sql");
        Path path = configured != null
                ? Path.of(configured)
                : Path.of("..", "..", "..", "infra", "db", "postgres", "schema.sql");
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("PostgreSQL schema not found: " + path.toAbsolutePath());
        }
        return path;
    }
}
