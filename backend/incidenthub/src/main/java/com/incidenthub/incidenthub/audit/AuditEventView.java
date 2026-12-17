package com.incidenthub.incidenthub.audit;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Evento del registro interno tal como se devuelve al administrador. */
public record AuditEventView(
        long id,
        OffsetDateTime occurredAt,
        String action,
        String outcome,
        UUID requestId,
        Long actorId,
        String resourceType,
        String resourceId,
        String detail) {
}
