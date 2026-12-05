package com.fleetpulse.apigateway.ratelimit;

import reactor.core.publisher.Mono;

/**
 * Contador de rate limit. Aisla el almacenamiento para poder sustituirlo en
 * tests por un contador en memoria (el plan permite mockear el RateLimiter
 * cuando no hay Redis/Docker disponibles).
 */
public interface RateLimitStore {

    /**
     * Incrementa la llave y le pone TTL solo la primera vez, para no reiniciar
     * la ventana en cada peticion.
     *
     * @return el contador de la ventana actual; vacio si no hay dato.
     */
    Mono<Long> increment(String key, java.time.Duration ttl);
}
