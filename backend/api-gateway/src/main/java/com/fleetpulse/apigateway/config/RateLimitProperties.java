package com.fleetpulse.apigateway.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Limites de peticiones por ruta, en el formato de llave documentado en
 * Confluence 5.3: {@code ratelimit:{scope}:{key}:{window}}.
 *
 * <p>El {@code scope} es el id de la ruta del gateway (track, osmand, api, ...),
 * {@code key} lo resuelve el {@code KeyResolver} (IMEI, usuario o IP) y
 * {@code window} es el numero de ventana, no el timestamp.
 */
@ConfigurationProperties("fleetpulse.ratelimit")
public class RateLimitProperties {

    /** Longitud de la ventana en segundos. */
    private long windowSeconds = 60;

    /** Limite por ventana para las rutas sin valor explicito en {@code routes}. */
    private int defaultRate = 20;

    /** Limite por ventana por id de ruta. */
    private Map<String, Integer> routes = new HashMap<>();

    public long getWindowSeconds() {
        return windowSeconds;
    }

    public void setWindowSeconds(long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public int getDefaultRate() {
        return defaultRate;
    }

    public void setDefaultRate(int defaultRate) {
        this.defaultRate = defaultRate;
    }

    public Map<String, Integer> getRoutes() {
        return routes;
    }

    public void setRoutes(Map<String, Integer> routes) {
        this.routes = routes;
    }
}
