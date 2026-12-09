package com.fleetpulse.apigateway.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Seguridad del borde: todo exige JWT salvo las rutas publicas de
 * {@code fleetpulse.gateway.security.public-paths}.
 *
 * <p>El token se valida con el decoder de Keycloak ({@code issuer-uri}). Un token
 * ausente o invalido responde 401 y la peticion nunca llega a core-api.
 *
 * <p>El CORS vive en {@code spring.cloud.gateway.globalcors}; aqui solo se deja
 * pasar el preflight {@code OPTIONS} para que no pida token.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebFluxSecurity
@EnableConfigurationProperties(GatewaySecurityProperties.class)
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, GatewaySecurityProperties properties) {
        http
            // Stateless at the edge: the session lives in Keycloak in the browser.
            .csrf(csrf -> csrf.disable())
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .logout(logout -> logout.disable())
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .pathMatchers(properties.publicPaths().toArray(new String[0])).permitAll()
                .anyExchange().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {
            }));
        return http.build();
    }
}
