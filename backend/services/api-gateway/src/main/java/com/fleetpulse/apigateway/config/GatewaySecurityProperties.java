package com.fleetpulse.apigateway.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Rutas que el gateway deja pasar sin JWT (Confluence 4.2, "Rutas publicas").
 *
 * <p>Son rutas explicitas: todo lo demas responde 401 antes de llegar al
 * backend. Se configuran con {@code fleetpulse.gateway.security.public-paths}.
 */
@ConfigurationProperties("fleetpulse.gateway.security")
public record GatewaySecurityProperties(List<String> publicPaths) {

    public GatewaySecurityProperties {
        if (publicPaths == null || publicPaths.isEmpty()) {
            publicPaths = List.of("/actuator/health");
        }
    }
}
