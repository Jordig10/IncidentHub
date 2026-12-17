package com.incidenthub.incidenthub.incident;

import java.util.Map;
import java.util.Set;

/**
 * Flujo de estados de R02: REPORTED → TRIAGED → IN_INVESTIGATION → CONTAINED → CLOSED,
 * con reapertura CLOSED → IN_INVESTIGATION. Cualquier otra transición se rechaza en el servidor.
 */
public enum IncidentStatus {
    REPORTED,
    TRIAGED,
    IN_INVESTIGATION,
    CONTAINED,
    CLOSED;

    private static final Map<IncidentStatus, Set<IncidentStatus>> ALLOWED = Map.of(
            REPORTED, Set.of(TRIAGED),
            TRIAGED, Set.of(IN_INVESTIGATION),
            IN_INVESTIGATION, Set.of(CONTAINED),
            CONTAINED, Set.of(CLOSED),
            CLOSED, Set.of(IN_INVESTIGATION));

    public boolean canTransitionTo(IncidentStatus target) {
        return ALLOWED.get(this).contains(target);
    }
}
