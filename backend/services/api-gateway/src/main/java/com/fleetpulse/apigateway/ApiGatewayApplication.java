package com.fleetpulse.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * API Gateway de FleetPulse: unico borde HTTP de la API (Confluence 4.2).
 *
 * <p>Valida el JWT de Keycloak, aplica rate limit sobre Redis, enruta a
 * core-api / assistant y agrega cabeceras de seguridad y X-Request-Id.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
