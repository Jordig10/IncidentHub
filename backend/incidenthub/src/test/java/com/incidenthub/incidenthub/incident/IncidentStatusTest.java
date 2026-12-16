package com.incidenthub.incidenthub.incident;

import static com.incidenthub.incidenthub.incident.IncidentStatus.CLOSED;
import static com.incidenthub.incidenthub.incident.IncidentStatus.CONTAINED;
import static com.incidenthub.incidenthub.incident.IncidentStatus.IN_INVESTIGATION;
import static com.incidenthub.incidenthub.incident.IncidentStatus.REPORTED;
import static com.incidenthub.incidenthub.incident.IncidentStatus.TRIAGED;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Test unitario (sin base de datos) de la máquina de estados de R02: las 25 combinaciones posibles. */
class IncidentStatusTest {

    private static final Set<String> ALLOWED = Set.of(
            "REPORTED->TRIAGED",
            "TRIAGED->IN_INVESTIGATION",
            "IN_INVESTIGATION->CONTAINED",
            "CONTAINED->CLOSED",
            "CLOSED->IN_INVESTIGATION");

    @Test
    @DisplayName("Solo se permiten las 5 transiciones del flujo (incluida la reapertura)")
    void onlyFlowTransitionsAreAllowed() {
        for (IncidentStatus from : IncidentStatus.values()) {
            for (IncidentStatus to : IncidentStatus.values()) {
                assertThat(from.canTransitionTo(to))
                        .as(from + "->" + to)
                        .isEqualTo(ALLOWED.contains(from + "->" + to));
            }
        }
    }

    @Test
    @DisplayName("No se puede saltar pasos ni quedarse en el mismo estado")
    void noShortcuts() {
        assertThat(REPORTED.canTransitionTo(CLOSED)).isFalse();
        assertThat(TRIAGED.canTransitionTo(CONTAINED)).isFalse();
        assertThat(IN_INVESTIGATION.canTransitionTo(IN_INVESTIGATION)).isFalse();
        assertThat(CLOSED.canTransitionTo(REPORTED)).isFalse();
    }
}
