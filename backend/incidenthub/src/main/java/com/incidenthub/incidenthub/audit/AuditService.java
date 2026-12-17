package com.incidenthub.incidenthub.audit;

import com.incidenthub.incidenthub.common.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Escribe y lee la base interna (incidenthub_audit).
 * Consultas siempre parametrizadas. No recibe nunca contraseñas, tokens ni cuerpos de petición:
 * el campo detail solo admite textos generados por el servidor.
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private static final int DETAIL_MAX = 255;

    private final JdbcClient jdbc;

    public AuditService(@Qualifier(AuditDataSourceConfig.QUALIFIER) DataSource auditDataSource) {
        this.jdbc = JdbcClient.create(auditDataSource);
    }

    public void record(AuditAction action, AuditOutcome outcome, Long actorId,
                       String resourceType, String resourceId, String detail) {
        HttpServletRequest request = currentRequest();
        try {
            jdbc.sql("""
                    INSERT INTO audit_event
                      (action, outcome, request_id, actor_id, resource_type, resource_id, detail, source_ip)
                    VALUES (:action, :outcome, :requestId, :actorId, :resourceType, :resourceId, :detail, :ip)
                    """)
                    .param("action", action.name())
                    .param("outcome", outcome.name())
                    .param("requestId", RequestIdFilter.current(request))
                    .param("actorId", actorId)
                    .param("resourceType", resourceType)
                    .param("resourceId", resourceId)
                    .param("detail", truncate(detail))
                    .param("ip", request == null ? null : request.getRemoteAddr())
                    .update();
        } catch (RuntimeException e) {
            // No se interrumpe la petición del usuario, pero queda constancia en el log del servidor.
            log.error("No se ha podido escribir en el registro interno: action={} outcome={}", action, outcome, e);
        }
    }

    public List<AuditEventView> latest(int limit) {
        return jdbc.sql("""
                SELECT id, occurred_at, action, outcome, request_id, actor_id, resource_type, resource_id, detail
                FROM audit_event ORDER BY id DESC LIMIT :limit
                """)
                .param("limit", limit)
                .query(AuditEventView.class)
                .list();
    }

    private static String truncate(String s) {
        return s == null || s.length() <= DETAIL_MAX ? s : s.substring(0, DETAIL_MAX);
    }

    private static HttpServletRequest currentRequest() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs
                ? attrs.getRequest() : null;
    }
}
