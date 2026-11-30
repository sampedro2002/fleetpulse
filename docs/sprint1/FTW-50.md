# FTW-50 — API Gateway (Spring Cloud Gateway)

`backend/api-gateway` deja de ser un esqueleto webmvc y pasa a ser el borde HTTP
reactivo de la API: valida el JWT de Keycloak, aplica rate limit por ruta sobre
Redis, enruta a `core-api` / `assistant` y agrega cabeceras de seguridad y
`X-Request-Id`.

## Stack y versiones

| Elemento | Versión | Nota |
| --- | --- | --- |
| Spring Boot | 4.1.3 | BOM del `build.gradle.kts` raíz |
| Spring Cloud train | `2025.1.5` | Built against Boot 4.0/4.1 (Framework 7.0.x). `2026.0.0` exige Boot 4.2 y quedaría por delante del Boot del repo |
| Gateway starter | `spring-cloud-starter-gateway-server-webflux` 5.0.5 | En SCG 5.x el starter se llama así; `spring-cloud-starter-gateway` quedó en 4.3.5 / Boot 3.5 |

El BOM de Spring Cloud se importa **en el `build.gradle.kts` del módulo**, porque
el build raíz solo importa el BOM de Spring Boot.

> **Prefijo de propiedades:** en SCG 5.x todo vive bajo
> `spring.cloud.gateway.server.webflux.*`, no bajo `spring.cloud.gateway.*`.
> Verificado con `GatewayProperties.PREFIX` en el jar resuelto.

## Qué se implementa

### Rutas (`application.yml`)

| Ruta | Destino | Variable |
| --- | --- | --- |
| `/api/public/track/**` | `core-api` | `CORE_API_URI` |
| `/api/osmand`, `/api/osmand/**` | `core-api` | `CORE_API_URI` |
| `/api/**` | `core-api` | `CORE_API_URI` |
| `/graphql`, `/graphql/**` | `core-api` | `CORE_API_URI` |
| `/ws/**` | `core-api` (WebSocket) | `CORE_API_URI` |
| `/assistant/**` | `assistant` | `ASSISTANT_URI` |

Los nombres por defecto (`http://core-api:8081`, `http://assistant:8080`) salen
de Confluence 4.2. El orden importa: las rutas públicas con límite propio van
antes de `/api/**`.

### Seguridad

- `SecurityConfig` con `@EnableWebFluxSecurity`: todo exige JWT salvo las rutas
  públicas explícitas de `fleetpulse.gateway.security.public-paths`
  (`/actuator/health`, `/actuator/info`, `/healthz`, `/api/public/**`,
  `/api/osmand/**`, `/api/positions`), más el preflight `OPTIONS`.
- El decoder se configura con `issuer-uri` (`KEYCLOAK_ISSUER_URI`). Token
  ausente o inválido → **401** y la petición nunca llega al backend.
- Stateless en el borde: CSRF, basic, form login y logout desactivados.
- CORS centralizado en `spring.cloud.gateway.server.webflux.globalcors`
  (`CORS_ALLOWED_ORIGINS`).

### Rate limit (`RequestRateLimiter` + Redis)

Formato de llave documentado en Confluence 5.3:

```
ratelimit:{scope}:{key}:{window}
```

- `scope` = id de la ruta del gateway (`track`, `osmand`, `api`, ...),
  `key` = lo que devuelve `ClientKeyResolver`,
  `window` = número de ventana (`epochSecond / windowSeconds`), no el timestamp.
- `ClientKeyResolver` resuelve la clave en este orden: IMEI (`X-IMEI` o query
  `imei`) → usuario (`sub` del JWT) → IP del cliente (primera de
  `X-Forwarded-For` si hay proxy delante).
- `RedisWindowRateLimiter` es el bean `rateLimiter` (`@Primary`, por delante del
  `redisRateLimiter` que trae Spring Cloud Gateway) y devuelve
  `X-RateLimit-Limit`, `X-RateLimit-Remaining` y `Retry-After`.
- `default-filters` aplica `RequestRateLimiter` a **todas** las rutas con
  `status-code: TOO_MANY_REQUESTS`.
- **Fail-open:** si Redis falla se permite la petición y se loguea un warning;
  el borde no cae por el límite.
- Límites por ruta: `track` 5/min por IP, `osmand` 1/min por IMEI, `api` 60/min,
  `graphql` 30/min, `assistant` 30/min (ajustables en `fleetpulse.ratelimit`).

`RateLimitStore` es la interfaz del contador: `RedisRateLimitStore` es la
implementación de QA/PROD (`INCR` + `EXPIRE` solo en el primer incremento, para
no reiniciar la ventana en cada petición).

### Filtros globales

- `RequestIdWebFilter` (orden máximo): genera `X-Request-Id` si no viene, lo
  propaga al backend, lo devuelve en la respuesta y lo loguea como parámetro
  explícito (no MDC: en Reactor el hilo cambia). Se aplica también a las 401.
- `SecurityHeadersWebFilter`: CSP, HSTS, `X-Content-Type-Options`,
  `X-Frame-Options`, `Referrer-Policy` y elimina `Server`. No sobrescribe
  cabeceras que el backend ya haya enviado.

## Tests

`./gradlew :backend:api-gateway:test` → **10 tests, 0 fallos** (BUILD SUCCESSFUL).

| Test | Comprueba |
| --- | --- |
| `healthIsPublicAndDoesNotNeedToken` | `/actuator/health` sin JWT → 200 |
| `withoutTokenReturns401AndNeverReachesBackend` | Sin token → 401 y el stub del backend no recibe nada |
| `invalidTokenReturns401` | Token con firma inválida → 401 |
| `validTokenIsProxiedToCoreApi` | Token válido → 200 con el cuerpo del backend |
| `exceedingRateLimitReturns429` | 2ª petición sobre el límite → 429 + `X-RateLimit-Limit` + `Retry-After` |
| `publicTrackDoesNotRequireToken` | `/api/public/track/{token}` sin JWT → 200 |
| `requestIdIsGeneratedWhenMissing` | Se genera `X-Request-Id` si el cliente no lo manda |
| `requestIdFromClientIsEchoedAndPropagated` | Se respeta el del cliente y llega al backend |
| `requestIdIsPresentOnUnauthorizedResponsesToo` | También en respuestas 401 |
| `securityHeadersArePresent` | CSP, HSTS, nosniff, DENY |

**Diseño de las pruebas** (el plan lo permite cuando Docker no está disponible):

- El backend se sustituye por un **stub HTTP del JDK** (`com.sun.net.httpserver`)
  que devuelve JSON y registra el `X-Request-Id` recibido; la URL se inyecta con
  `@DynamicPropertySource` (`CORE_API_URI`).
- El decoder de Keycloak se sustituye con `@MockitoBean ReactiveJwtDecoder`
  (no hay IdP en las pruebas).
- El rate limit usa un **contador en memoria** (`InMemoryRateLimitStore`, bean
  `@Primary` sobre `RateLimitStore`) con la misma semantica que Redis, limpio en
  cada `@BeforeEach`. El plan permite mockear el `RateLimiter` cuando no hay
  Redis/Docker; el daemon de Docker no está levantado en este entorno, así que
  no se usan Testcontainers.
- `management.health.redis.enabled=false` en las properties de test: sin Redis
  el indicador de salud marcaría DOWN (503) en `/actuator/health`.

## Compose

Se agregó el servicio `api-gateway` a `infra/compose.yaml` (no estaba):

- `build` desde `backend/api-gateway/Dockerfile` (multi-stage, JRE 21,
  usuario no root). El `Dockerfile` y el `.dockerignore` los aporta **FTW-42**
  (CI/CD); este ticket no los duplica para evitar conflictos al fusionar.
- Puerto del host `${GATEWAY_PORT:-8081}` → 8080 interno (Keycloak ya publica
  8080 en el host).
- Variables alineadas: `CORE_API_URI`, `ASSISTANT_URI`, `KEYCLOAK_ISSUER_URI`,
  `REDIS_HOST`/`REDIS_PORT`, `CORS_ALLOWED_ORIGINS`.
- `depends_on: redis, keycloak`.
- `.env.example` actualizado con `GATEWAY_PORT`, `CORE_API_URI`,
  `ASSISTANT_URI` y `REDIS_HOST`.

Validación: `docker compose -f infra/compose.yaml config -q` → **exit 0**.

## Validación ejecutada

```
./gradlew :backend:api-gateway:test --rerun-tasks   -> exit 0, BUILD SUCCESSFUL
   10 tests, 0 failures, 0 errors, 0 skipped (0.68s)
docker compose -f infra/compose.yaml config -q      -> exit 0
```

## Diferencias con la documentación

- **Prefijo SCG:** los ejemplos de la Confluence usan `spring.cloud.gateway.*`;
  con la versión resuelta (5.0.5) el prefijo real es
  `spring.cloud.gateway.server.webflux.*`.
- **Puerto del gateway:** 4.2 lo sitúa en `8080` interno (así está en compose,
  dentro de la red). En el host, `8081` para no chocar con Keycloak.
- **`/api/positions`:** en 4.2 es ruta pública; aquí se lista en
  `public-paths` y enruta por la regla `/api/**`.
