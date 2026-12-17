package com.incidenthub.incidenthub.incident;

import com.incidenthub.incidenthub.security.CurrentUser;
import com.incidenthub.incidenthub.user.Role;
import org.springframework.security.access.AccessDeniedException;

/**
 * Permisos sobre un incidente concreto (el rol ya se comprueba en el controlador).
 * Una denegación lanza AccessDeniedException: la API responde 403 y se registra ACCESS_DENIED.
 */
final class IncidentPolicy {

    private IncidentPolicy() {
    }

    /** Un empleado solo ve sus incidentes; analistas y administradores ven todos (amenaza E2). */
    static void checkCanView(CurrentUser user, Incident incident) {
        if (user.is(Role.EMPLOYEE) && !user.id().equals(incident.getReporterId())) {
            throw new AccessDeniedException("El incidente no pertenece a este empleado");
        }
    }

    /** Solo el analista asignado cambia el estado del incidente. */
    static void checkCanChangeStatus(CurrentUser analyst, Incident incident) {
        if (!analyst.id().equals(incident.getAssigneeId())) {
            throw new AccessDeniedException("El incidente no está asignado a este analista");
        }
    }
}
