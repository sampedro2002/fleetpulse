package com.fleetpulse.apigateway;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.fleetpulse.apigateway.config.ClientKeyResolver;
import com.fleetpulse.apigateway.filter.RequestIdWebFilter;
import com.fleetpulse.apigateway.filter.SecurityHeadersWebFilter;
import com.fleetpulse.apigateway.ratelimit.RateLimitStore;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Pruebas del borde (FTW-50): 401 sin token, token valido que si llega al
 * backend, 429 al superar el limite, X-Request-Id y cabeceras de seguridad.
 *
 * <p>El backend se reemplaza por un stub HTTP del JDK (no hay core-api en esta
 * rama) y el rate limit usa un contador en memoria: el plan permite mockear el
 * RateLimiter cuando no hay Redis/Docker disponibles.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        // Long window so the rate-limit window never changes between tests.
        "fleetpulse.ratelimit.window-seconds=3600",
        "fleetpulse.ratelimit.routes.track=1",
        "fleetpulse.ratelimit.routes.track-root=1",
        "fleetpulse.ratelimit.routes.osmand=1",
        // Without Redis the health indicator would report DOWN (503); the rate
        // limit already runs on the in-memory store in tests, so the gateway
        // health check runs with Redis disabled.
        "management.health.redis.enabled=false"
    })
@AutoConfigureWebTestClient
class ApiGatewayApplicationTests {

    private static final String BODY_OK = "{\"source\":\"stub-core-api\"}";

    /** Stub de core-api: registra el X-Request-Id que llega desde el gateway. */
    private static final AtomicReference<String> forwardedRequestId = new AtomicReference<>();

    private static HttpServer stub;

    /** Stub of gps-gateway (FTW-130): OsmAnd positions must reach it, not core-api. */
    private static final String BODY_GPS = "{\"source\":\"stub-gps-gateway\"}";
    private static HttpServer gpsStub;

    @DynamicPropertySource
    static void coreApiUri(DynamicPropertyRegistry registry) throws IOException {
        if (stub == null) {
            stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            stub.createContext("/api", exchange -> {
                forwardedRequestId.set(exchange.getRequestHeaders().getFirst(RequestIdWebFilter.HEADER));
                byte[] body = BODY_OK.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                // core-api also answers CORS since FTW-56: echo the origin like it does.
                String origin = exchange.getRequestHeaders().getFirst("Origin");
                if (origin != null) {
                    exchange.getResponseHeaders().add("Access-Control-Allow-Origin", origin);
                    exchange.getResponseHeaders().add("Access-Control-Allow-Credentials", "true");
                    exchange.getResponseHeaders().add("Vary", "Origin");
                }
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            // FTW-60: WebSocket handshake path of core-api.
            stub.createContext("/ws", exchange -> {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
            });
            stub.start();
        }
        registry.add("CORE_API_URI", () -> "http://127.0.0.1:" + stub.getAddress().getPort());
        if (gpsStub == null) {
            gpsStub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            gpsStub.createContext("/api/osmand", exchange -> {
                byte[] body = BODY_GPS.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            gpsStub.start();
        }
        registry.add("GPS_GATEWAY_UPSTREAM", () -> "http://127.0.0.1:" + gpsStub.getAddress().getPort());
    }

    /** Sustituye al decoder de Keycloak: no hay IdP en las pruebas. */
    @MockitoBean
    ReactiveJwtDecoder jwtDecoder;

    @Autowired
    WebTestClient client;

    /** El almacén en memoria se comparte entre métodos: se limpia por test. */
    @Autowired
    RateLimitStore rateLimitStore;

    @LocalServerPort
    int port;

    @BeforeEach
    void stubDecoder() {
        ((InMemoryRateLimitStore) rateLimitStore).clear();
        Jwt jwt = new Jwt(
            "valid-token",
            Instant.now(),
            Instant.now().plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of("sub", "tester", "scope", "fleet"));
        when(jwtDecoder.decode(anyString())).thenReturn(Mono.just(jwt));
    }

    // ------------------------------------------------------------------ health

    @Test
    void healthIsPublicAndDoesNotNeedToken() {
        client.get().uri("/actuator/health")
            .exchange()
            .expectStatus().isOk();
    }

    // ------------------------------------------------------------- 401 / token

    @Test
    void withoutTokenReturns401AndNeverReachesBackend() {
        forwardedRequestId.set(null);

        client.get().uri("/api/vehicles")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED);

        org.junit.jupiter.api.Assertions.assertNull(forwardedRequestId.get(),
            "una peticion sin token no debe llegar al backend");
    }

    @Test
    void invalidTokenReturns401() {
        when(jwtDecoder.decode(anyString()))
            .thenReturn(Mono.error(new BadJwtException("firma invalida")));

        client.get().uri("/api/vehicles")
            .header("Authorization", "Bearer token-basura")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void validTokenIsProxiedToCoreApi() {
        forwardedRequestId.set(null);

        client.get().uri("/api/vehicles")
            .header("Authorization", "Bearer token-valido")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo(BODY_OK);

        org.junit.jupiter.api.Assertions.assertNotNull(forwardedRequestId.get(),
            "el X-Request-Id debe propagarse al backend");
    }

    // ------------------------------------------------------------ rate limit

    @Test
    void exceedingRateLimitReturns429() {
        // The `track` route (/api/public/track/**) is limited to 1 request per
        // window by the properties of this test class.
        client.get().uri("/api/public/track/abc123")
            .exchange()
            .expectStatus().isOk();

        client.get().uri("/api/public/track/abc123")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
            .expectHeader().exists("X-RateLimit-Limit")
            .expectHeader().exists("Retry-After");
    }

    @Test
    void osmandPositionsGoToGpsGatewayWithoutToken() {
        client.post().uri("/api/osmand?id=356938035643809&lat=-0.22&lon=-78.49&timestamp=1765368000")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo(BODY_GPS);
    }

    @Test
    void osmandRateLimitIsPerImeiNotPerIp() {
        String position = "/api/osmand?lat=0&lon=0&timestamp=1765368000&id=";
        client.post().uri(position + "111111111111111").exchange().expectStatus().isOk();
        // Same client IP, other device: its own bucket.
        client.post().uri(position + "222222222222222").exchange().expectStatus().isOk();
        client.post().uri(position + "111111111111111").exchange()
            .expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void publicTrackDoesNotRequireToken() {
        client.get().uri("/api/public/track/sin-cuenta")
            .exchange()
            .expectStatus().isOk()
            .expectBody(String.class).isEqualTo(BODY_OK);
    }

    @Test
    void webSocketHandshakeDoesNotRequireToken() {
        // FTW-60: core-api checks the token on the STOMP CONNECT, not on the handshake.
        client.get().uri("/ws")
            .exchange()
            .expectStatus().isOk();
    }

    // ------------------------------------------------------- X-Request-Id

    @Test
    void requestIdIsGeneratedWhenMissing() {
        client.get().uri("/api/vehicles")
            .header("Authorization", "Bearer token-valido")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().value(RequestIdWebFilter.HEADER, value ->
                org.junit.jupiter.api.Assertions.assertFalse(value.isBlank()));
    }

    @Test
    void requestIdFromClientIsEchoedAndPropagated() {
        forwardedRequestId.set(null);

        client.get().uri("/api/vehicles")
            .header("Authorization", "Bearer token-valido")
            .header(RequestIdWebFilter.HEADER, "ci-abc-123")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().valueEquals(RequestIdWebFilter.HEADER, "ci-abc-123");

        org.junit.jupiter.api.Assertions.assertEquals("ci-abc-123", forwardedRequestId.get());
    }

    @Test
    void requestIdIsPresentOnUnauthorizedResponsesToo() {
        client.get().uri("/api/vehicles")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            .expectHeader().exists(RequestIdWebFilter.HEADER);
    }

    // ------------------------------------------------------------- CORS

    @Test
    void corsHeadersAreNotDuplicatedWhenCoreApiAlsoSendsThem() {
        client.get().uri("/api/vehicles")
            .header("Authorization", "Bearer token-valido")
            .header("Origin", "http://localhost:5173")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().values("Access-Control-Allow-Origin", values ->
                org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of("http://localhost:5173"), values))
            .expectHeader().values("Access-Control-Allow-Credentials", values ->
                org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of("true"), values));
    }

    // --------------------------------------------------------- cabeceras

    @Test
    void securityHeadersArePresent() {
        client.get().uri("/actuator/health")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().valueEquals(SecurityHeadersWebFilter.X_CONTENT_TYPE, "nosniff")
            .expectHeader().valueEquals(SecurityHeadersWebFilter.X_FRAME, "DENY")
            .expectHeader().exists(SecurityHeadersWebFilter.CSP)
            .expectHeader().valueEquals(SecurityHeadersWebFilter.HSTS, SecurityHeadersWebFilter.HSTS_VALUE)
            .expectHeader().valueEquals(
                SecurityHeadersWebFilter.REFERRER, "strict-origin-when-cross-origin")
            .expectHeader().valueEquals(
                SecurityHeadersWebFilter.PERMISSIONS, SecurityHeadersWebFilter.PERMISSIONS_VALUE);
    }

    /** Also the responses that never reach the backend (FTW-101). */
    @Test
    void securityHeadersArePresentOnUnauthorizedResponses() {
        client.get().uri("/api/vehicles")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            .expectHeader().valueEquals(SecurityHeadersWebFilter.X_CONTENT_TYPE, "nosniff")
            .expectHeader().valueEquals(SecurityHeadersWebFilter.X_FRAME, "DENY")
            .expectHeader().exists(SecurityHeadersWebFilter.CSP)
            .expectHeader().valueEquals(SecurityHeadersWebFilter.HSTS, SecurityHeadersWebFilter.HSTS_VALUE)
            .expectHeader().exists(SecurityHeadersWebFilter.REFERRER)
            .expectHeader().valueEquals(
                SecurityHeadersWebFilter.PERMISSIONS, SecurityHeadersWebFilter.PERMISSIONS_VALUE);
    }

    // ----------------------------------------------------------- configs

    /**
     * Contador en memoria con la misma semantica que Redis (INCR + EXPIRE).
     * Se registra con {@code @Primary} para sustituir a {@code RedisRateLimitStore}.
     */
    @TestConfiguration
    static class InMemoryRateLimitConfig {

        @Bean
        @Primary
        RateLimitStore rateLimitStore() {
            return new InMemoryRateLimitStore();
        }
    }

    static final class InMemoryRateLimitStore implements RateLimitStore {

        private final ConcurrentHashMap<String, long[]> counters = new ConcurrentHashMap<>();

        @Override
        public Mono<Long> increment(String key, Duration ttl) {
            return Mono.fromCallable(() -> {
                long now = System.currentTimeMillis();
                long[] entry = counters.compute(key, (ignored, current) -> {
                    if (current == null || current[1] <= now) {
                        return new long[] {1L, now + ttl.toMillis()};
                    }
                    current[0]++;
                    return current;
                });
                return entry[0];
            });
        }

        void clear() {
            counters.clear();
        }
    }
}
