package com.fleetpulse.apigateway.filter;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Correlacion de logs: genera {@code X-Request-Id} si no viene, lo propaga al
 * backend y lo registra en la respuesta y en el log.
 *
 * <p>Filtro global (WebFilter) con la mayor precedencia: se aplica a todas las
 * respuestas, incluidas las 401 que no llegan a la cadena de filtros del
 * gateway. El id se registra como parametro explicito del log (no via MDC):
 * en Reactor el hilo cambia y el ThreadLocal dejaria residuos en otras
 * peticiones.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdWebFilter implements WebFilter {

    public static final String HEADER = "X-Request-Id";

    private static final Logger log = LoggerFactory.getLogger(RequestIdWebFilter.class);

    /** Formato aceptado: evita inyectar saltos de linea en los logs. */
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(HEADER);
        String requestId = (incoming != null && VALID.matcher(incoming).matches())
            ? incoming
            : UUID.randomUUID().toString();

        ServerHttpRequest request = exchange.getRequest().mutate()
            .headers(headers -> headers.set(HEADER, requestId))
            .build();
        ServerWebExchange mutated = exchange.mutate().request(request).build();
        mutated.getResponse().getHeaders().set(HEADER, requestId);

        long start = System.nanoTime();
        return chain.filter(mutated)
            .doFinally(signal -> {
                log.info("requestId={} method={} path={} status={} signal={} durationMs={}",
                    requestId,
                    mutated.getRequest().getMethod(),
                    mutated.getRequest().getPath().value(),
                    mutated.getResponse().getStatusCode(),
                    signal,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
            });
    }
}
