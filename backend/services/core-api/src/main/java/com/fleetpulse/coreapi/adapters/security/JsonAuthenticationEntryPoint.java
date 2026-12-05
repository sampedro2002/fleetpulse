package com.fleetpulse.coreapi.adapters.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * 401 for a missing, expired or invalid token. Keeps the standard {@code WWW-Authenticate: Bearer}
 * header and adds the JSON body of 4.6. The body never says why the token failed.
 */
@Component
class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final AuthenticationEntryPoint bearer = new BearerTokenAuthenticationEntryPoint();
    private final ApiErrorWriter errors;

    JsonAuthenticationEntryPoint(ApiErrorWriter errors) {
        this.errors = errors;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException, ServletException {
        bearer.commence(request, response, exception);
        errors.write(response, HttpStatus.UNAUTHORIZED.value(), "UNAUTHORIZED", "A valid bearer token is required");
    }
}
