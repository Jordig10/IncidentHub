package com.incidenthub.incidenthub.security;

import com.incidenthub.incidenthub.audit.AuditAction;
import com.incidenthub.incidenthub.audit.AuditOutcome;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.common.ApiError;
import com.incidenthub.incidenthub.common.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Respuestas 401/403 en el mismo formato JSON que el resto de errores. Los 403 se registran (E8). */
@Component
public class JsonSecurityHandlers {

    private final JsonMapper json;
    private final AuditService audit;

    public JsonSecurityHandlers(JsonMapper json, AuditService audit) {
        this.json = json;
        this.audit = audit;
    }

    public AuthenticationEntryPoint unauthorized() {
        return (request, response, ex) -> {
            response.setHeader("WWW-Authenticate", "Bearer");
            write(request, response, 401, "Unauthorized", "Autenticación requerida o token no válido");
        };
    }

    public AccessDeniedHandler forbidden() {
        return (request, response, ex) -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            Long actorId = auth instanceof JwtAuthenticationToken jwt ? CurrentUser.from(jwt.getToken()).id() : null;
            audit.record(AuditAction.ACCESS_DENIED, AuditOutcome.DENIED, actorId, null, null,
                    request.getMethod() + " " + request.getRequestURI());
            write(request, response, 403, "Forbidden", "No tienes permiso para esta operación");
        };
    }

    private void write(HttpServletRequest req, HttpServletResponse res, int status, String error, String msg)
            throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        json.writeValue(res.getOutputStream(),
                ApiError.of(status, error, msg, RequestIdFilter.current(req).toString()));
    }
}
