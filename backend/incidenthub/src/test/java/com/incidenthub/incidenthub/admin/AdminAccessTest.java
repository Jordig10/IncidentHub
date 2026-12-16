package com.incidenthub.incidenthub.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incidenthub.incidenthub.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

/**
 * TDD ciclo 1 · Permisos (R01, amenaza E8 Elevation of Privilege).
 * Solo el perfil ADMIN puede gestionar usuarios y consultar el registro interno,
 * aunque el resto de perfiles llamen directamente a la API sin pasar por React.
 */
class AdminAccessTest extends IntegrationTest {

    @Test
    @DisplayName("ADMIN lista usuarios: 200 y sin hashes de contraseña")
    void adminCanListUsers() throws Exception {
        String token = login("admin1", "Admin1!");
        mvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem("empleado1")))
                .andExpect(jsonPath("$[*].role", hasItem("ADMIN")))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("$2y$"))));
    }

    @Test
    @DisplayName("EMPLOYEE llama al endpoint de admin: 403 y queda registrado ACCESS_DENIED")
    void employeeIsForbiddenAndAudited() throws Exception {
        String token = login("empleado1", "Empleado1!");
        MvcResult res = mvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden())
                .andReturn();

        UUID requestId = UUID.fromString(res.getResponse().getHeader("X-Request-Id"));
        Map<String, Object> event = auditDb()
                .sql("SELECT * FROM audit_event WHERE request_id = :id")
                .param("id", requestId)
                .query().singleRow();
        assertThat(event.get("action")).isEqualTo("ACCESS_DENIED");
        assertThat(event.get("outcome")).isEqualTo("DENIED");
        assertThat(event.get("actor_id")).isNotNull();
        assertThat((String) event.get("detail")).contains("/api/admin/users");
    }

    @Test
    @DisplayName("ANALYST tampoco puede: 403")
    void analystIsForbidden() throws Exception {
        String token = login("analista1", "Analista1!");
        mvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Sin token: 401")
    void anonymousIsUnauthorized() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Registro interno: ADMIN lo consulta (200), EMPLOYEE no (403)")
    void auditLogOnlyForAdmin() throws Exception {
        String admin = login("admin1", "Admin1!");
        mvc.perform(get("/api/admin/audit").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action", hasItem("LOGIN")));

        String employee = login("empleado1", "Empleado1!");
        mvc.perform(get("/api/admin/audit").header(HttpHeaders.AUTHORIZATION, bearer(employee)))
                .andExpect(status().isForbidden());
    }
}
