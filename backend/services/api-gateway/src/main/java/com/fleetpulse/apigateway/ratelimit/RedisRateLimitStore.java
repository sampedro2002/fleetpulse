package com.fleetpulse.apigateway.ratelimit;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Contador {@code INCR + EXPIRE} sobre Redis, el almacen usado en QA/PROD.
 *
 * <p>La expiracion solo se aplica al primer incremento: si se aplicara en cada
 * peticion, la ventana se reiniciaria y nunca se alcanzaria el limite.
 */
@Component
public class RedisRateLimitStore implements RateLimitStore {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimitStore.class);

    private final ReactiveStringRedisTemplate redis;

    public RedisRateLimitStore(ReactiveStringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Mono<Long> increment(String key, Duration ttl) {
        return redis.opsForValue()
            .increment(key)
            .flatMap(count -> {
                if (count != null && count == 1L) {
                    return redis.expire(key, ttl).thenReturn(count);
                }
                return Mono.just(count);
            })
            .onErrorResume(error -> {
                // Fail-open (5.3): with Redis down the gateway must not block
                // traffic. Degrading the limit beats taking the edge down.
                log.warn("rate limit no disponible, se permite la peticion: key={} causa={}",
                    key, error.toString());
                return Mono.just(0L);
            });
    }
}
