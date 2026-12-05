package com.fleetpulse.coreapi.adapters.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * 403 for a valid token whose roles do not allow the action. The rules per endpoint come with
 * FTW-94 ({@code @PreAuthorize}); this keeps their answer in the JSON format of 4.6.
 */
@Component
class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final AccessDeniedHandler bearer = new BearerTokenAccessDeniedHandler();
    private final ApiErrorWriter errors;

    JsonAccessDeniedHandler(ApiErrorWriter errors) {
        this.errors = errors;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException, ServletException {
        bearer.handle(request, response, exception);
        errors.write(response, HttpStatus.FORBIDDEN.value(), "FORBIDDEN", "Your role does not allow this action");
    }
}
