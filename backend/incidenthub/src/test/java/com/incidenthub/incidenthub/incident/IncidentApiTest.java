package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incidenthub.incidenthub.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * R02 / R03 · Contrato HTTP de incidentes, estados y comentarios.
 * Amenazas: E2 (IDOR, acceso a incidentes ajenos) y E5 (cambio de estado sin traza).
 * Permiso sobre el recurso: un empleado solo accede a sus incidentes y un analista solo cambia
 * el estado de los incidentes que tiene asignados. Ambos casos responden 403 y quedan registrados.
 * Cada test crea sus propios incidentes para no depender del orden de ejecución.
 */
class IncidentApiTest extends IntegrationTest {

    private String empleado1;
    private String empleado2;
    private String analista;
    private String admin;

    @BeforeEach
    void tokens() throws Exception {
        empleado1 = login("empleado1", "Empleado1!");
        empleado2 = login("empleado2", "Empleado2!");
        analista = login("analista1", "Analista1!");
        admin = login("admin1", "Admin1!");
    }

    private ResultActions postJson(String token, String url, String json) throws Exception {
        return mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions patchJson(String token, String url, String json) throws Exception {
        return mvc.perform(patch(url).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createIncident(String token) throws Exception {
        String body = postJson(token, "/api/incidents", """
                {"title":"Correo sospechoso","description":"Me piden la contraseña",
                 "affectedAsset":"Correo","severity":"MEDIUM"}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void assign(long id) throws Exception {
        postJson(analista, "/api/incidents/" + id + "/assign", "{}").andExpect(status().isOk());
    }

    private Map<String, Object> auditEventOf(MvcResult res) {
        UUID requestId = UUID.fromString(res.getResponse().getHeader("X-Request-Id"));
        return auditDb().sql("SELECT * FROM audit_event WHERE request_id = :id")
                .param("id", requestId).query().singleRow();
    }

    // ---------- Crear (Empleado) ----------

    @Test
    @DisplayName("Empleado crea incidente: 201, estado REPORTED, reportante = usuario del token y queda registrado")
    void employeeCreatesIncident() throws Exception {
        MvcResult res = postJson(empleado1, "/api/incidents", """
                {"title":"Portátil robado","description":"En el tren","affectedAsset":"PC-099",
                 "severity":"HIGH","reporterId":3,"status":"CLOSED"}""")
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.status").value("REPORTED"))
                .andExpect(jsonPath("$.reporterUsername").value("empleado1"))
                .andReturn();

        Map<String, Object> event = auditEventOf(res);
        assertThat(event.get("action")).isEqualTo("INCIDENT_CREATE");
        assertThat(event.get("outcome")).isEqualTo("SUCCESS");
        assertThat(event.get("resource_type")).isEqualTo("INCIDENT");
    }

    @Test
    @DisplayName("Datos inválidos al crear: 400 con errores por campo")
    void createValidation() throws Exception {
        postJson(empleado1, "/api/incidents", """
                {"title":"","description":"x","affectedAsset":"x","severity":"ENORME"}""")
                .andExpect(status().isBadRequest());
        postJson(empleado1, "/api/incidents", """
                {"title":"","description":"","affectedAsset":"","severity":null}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.severity").exists());
    }

    @Test
    @DisplayName("El administrador no reporta incidentes: 403")
    void adminCannotCreate() throws Exception {
        postJson(admin, "/api/incidents", """
                {"title":"t","description":"d","affectedAsset":"a","severity":"LOW"}""")
                .andExpect(status().isForbidden());
    }

    // ---------- Consultar (E2 · IDOR) ----------

    @Test
    @DisplayName("Empleado solo lista sus incidentes; el analista los ve todos")
    void listingDependsOnProfile() throws Exception {
        createIncident(empleado1);
        createIncident(empleado2);

        getAs(empleado1, "/api/incidents")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].reporterUsername", everyItem(is("empleado1"))));

        getAs(analista, "/api/incidents")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].reporterUsername", hasItem("empleado1")))
                .andExpect(jsonPath("$[*].reporterUsername", hasItem("empleado2")));
    }

    @Test
    @DisplayName("IDOR: empleado2 pide el incidente de empleado1 → 403 y ACCESS_DENIED; el propietario → 200")
    void employeeCannotReadOthersIncident() throws Exception {
        long id = createIncident(empleado1);
        MvcResult denied = getAs(empleado2, "/api/incidents/" + id)
                .andExpect(status().isForbidden())
                .andReturn();
        Map<String, Object> event = auditEventOf(denied);
        assertThat(event.get("action")).isEqualTo("ACCESS_DENIED");
        assertThat(event.get("outcome")).isEqualTo("DENIED");

        getAs(empleado1, "/api/incidents/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.history[0].toStatus").value("REPORTED"));
    }

    @Test
    @DisplayName("Incidente inexistente: 404")
    void unknownIncidentIsNotFound() throws Exception {
        getAs(analista, "/api/incidents/999999").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Sin token: 401 al listar y al crear")
    void anonymousIsUnauthorized() throws Exception {
        mvc.perform(get("/api/incidents")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Filtro por estado")
    void filterByStatus() throws Exception {
        createIncident(empleado1);
        getAs(analista, "/api/incidents?status=REPORTED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", everyItem(is("REPORTED"))));
        getAs(analista, "/api/incidents?status=NO_EXISTE").andExpect(status().isBadRequest());
    }

    // ---------- Asignar y cambiar estado (Analista) ----------

    @Test
    @DisplayName("El analista se asigna un incidente")
    void analystAssignsToSelf() throws Exception {
        long id = createIncident(empleado1);
        postJson(analista, "/api/incidents/" + id + "/assign", "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeUsername").value("analista1"));
        postJson(empleado1, "/api/incidents/" + id + "/assign", "{}")
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Empleado y administrador no pueden cambiar estados: 403")
    void onlyAnalystChangesStatus() throws Exception {
        long id = createIncident(empleado1);
        patchJson(empleado1, "/api/incidents/" + id + "/status", "{\"status\":\"TRIAGED\"}")
                .andExpect(status().isForbidden());
        patchJson(admin, "/api/incidents/" + id + "/status", "{\"status\":\"TRIAGED\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("El analista solo cambia el estado de incidentes asignados a él: 403 si no lo está")
    void analystMustBeAssignee() throws Exception {
        long id = createIncident(empleado1);
        patchJson(analista, "/api/incidents/" + id + "/status", "{\"status\":\"TRIAGED\"}")
                .andExpect(status().isForbidden());
        getAs(analista, "/api/incidents/" + id).andExpect(jsonPath("$.status").value("REPORTED"));

        assign(id);
        patchJson(analista, "/api/incidents/" + id + "/status", "{\"status\":\"TRIAGED\"}")
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Flujo completo con reapertura: REPORTED → TRIAGED → IN_INVESTIGATION → CONTAINED → CLOSED → IN_INVESTIGATION")
    void fullFlowWithReopen() throws Exception {
        long id = createIncident(empleado1);
        assign(id);
        for (String target : new String[] {"TRIAGED", "IN_INVESTIGATION", "CONTAINED", "CLOSED", "IN_INVESTIGATION"}) {
            patchJson(analista, "/api/incidents/" + id + "/status", "{\"status\":\"" + target + "\"}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(target));
        }
        getAs(analista, "/api/incidents/" + id).andExpect(jsonPath("$.history.length()").value(6));
    }

    @Test
    @DisplayName("Transición válida: 200, historial y evento INCIDENT_STATUS_CHANGE con ORIGEN->DESTINO")
    void validTransitionIsTraced() throws Exception {
        long id = createIncident(empleado1);
        assign(id);
        MvcResult res = patchJson(analista, "/api/incidents/" + id + "/status", "{\"status\":\"TRIAGED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRIAGED"))
                .andExpect(jsonPath("$.history[1].fromStatus").value("REPORTED"))
                .andExpect(jsonPath("$.history[1].toStatus").value("TRIAGED"))
                .andReturn();

        Map<String, Object> event = auditEventOf(res);
        assertThat(event.get("action")).isEqualTo("INCIDENT_STATUS_CHANGE");
        assertThat(event.get("outcome")).isEqualTo("SUCCESS");
        assertThat(event.get("resource_id")).isEqualTo(String.valueOf(id));
        assertThat(event.get("detail")).isEqualTo("REPORTED->TRIAGED");
        assertThat(event.get("actor_id")).isNotNull();
    }

    @Test
    @DisplayName("Transición inválida REPORTED→CLOSED: 409 y evento FAILURE")
    void invalidTransitionIsRejected() throws Exception {
        long id = createIncident(empleado1);
        assign(id);
        MvcResult res = patchJson(analista, "/api/incidents/" + id + "/status", "{\"status\":\"CLOSED\"}")
                .andExpect(status().isConflict())
                .andReturn();

        Map<String, Object> event = auditEventOf(res);
        assertThat(event.get("action")).isEqualTo("INCIDENT_STATUS_CHANGE");
        assertThat(event.get("outcome")).isEqualTo("FAILURE");
        getAs(analista, "/api/incidents/" + id).andExpect(jsonPath("$.status").value("REPORTED"));
    }

    // ---------- Comentarios (R03) ----------

    @Test
    @DisplayName("Comentarios: propietario y analista sí (201); otro empleado no (403); texto guardado tal cual")
    void comments() throws Exception {
        long id = createIncident(empleado1);
        String payload = "<img src=x onerror=alert(1)>";

        postJson(empleado1, "/api/incidents/" + id + "/comments", "{\"body\":\"" + payload + "\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value(payload))
                .andExpect(jsonPath("$.authorUsername").value("empleado1"));
        postJson(analista, "/api/incidents/" + id + "/comments", "{\"body\":\"Revisando\"}")
                .andExpect(status().isCreated());
        postJson(empleado2, "/api/incidents/" + id + "/comments", "{\"body\":\"hola\"}")
                .andExpect(status().isForbidden());
        postJson(empleado1, "/api/incidents/" + id + "/comments", "{\"body\":\"\"}")
                .andExpect(status().isBadRequest());

        getAs(empleado1, "/api/incidents/" + id)
                .andExpect(header().string("Content-Type", "application/json"))
                .andExpect(jsonPath("$.comments.length()").value(2));
    }
}
