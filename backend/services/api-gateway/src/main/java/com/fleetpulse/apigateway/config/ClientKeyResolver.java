package com.fleetpulse.apigateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import com.fleetpulse.apigateway.ratelimit.RedisWindowRateLimiter;
import org.springframework.context.annotation.Primary;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Clave del rate limit en el formato de 5.3 ({@code ratelimit:{scope}:{key}:{window}}).
 *
 * <p>Precedencia:
 * <ol>
 *   <li>IMEI in {@code X-IMEI}, the query param {@code imei}, or {@code id} on {@code /api/osmand} (OsmAnd ingestion);
 *       es la clave por dispositivo que pide 5.3 para {@code /api/osmand}.</li>
 *   <li>Usuario autenticado (sub del JWT).</li>
 *   <li>IP del cliente, tomando la primera de {@code X-Forwarded-For} cuando
 *       hay proxy delante (Caddy/ALB). Es la clave de {@code /api/public/track}.</li>
 * </ol>
 *
 * <p>Bean {@code keyResolver} + {@code @Primary}: el
 * {@code RequestRateLimiterGatewayFilterFactory} inyecta un {@code KeyResolver}
 * y este gana sobre el {@code principalNameKeyResolver} por defecto.
 */
@Component("keyResolver")
@Primary
public class ClientKeyResolver implements KeyResolver {

    public static final String HEADER_IMEI = "X-IMEI";

    @Override
    public Mono<String> resolve(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();

        String imei = request.getHeaders().getFirst(HEADER_IMEI);
        if (imei == null || imei.isBlank()) {
            imei = request.getQueryParams().getFirst("imei");
        }
        // OsmAnd / Traccar Client send the IMEI as `id` (FTW-130). Only on that route: elsewhere
        // `id` is an ordinary parameter and must not pick the caller's bucket.
        if ((imei == null || imei.isBlank()) && request.getPath().value().startsWith("/api/osmand")) {
            imei = request.getQueryParams().getFirst("id");
        }
        if (imei != null && !imei.isBlank()) {
            return Mono.just("imei:" + RedisWindowRateLimiter.sanitize(imei));
        }

        return exchange.getPrincipal()
            .map(principal -> "user:" + RedisWindowRateLimiter.sanitize(principal.getName()))
            .defaultIfEmpty("ip:" + RedisWindowRateLimiter.sanitize(clientIp(request)));
    }

    static String clientIp(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        if (request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }
}
