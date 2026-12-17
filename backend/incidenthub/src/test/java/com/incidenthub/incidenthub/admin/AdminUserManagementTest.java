package com.incidenthub.incidenthub.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incidenthub.incidenthub.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Gestión de cuentas por el perfil Administrador (R01): crear un usuario y cambiar su rol.
 * Contrato HTTP y permisos: solo ADMIN (403 al resto, 401 sin token), validación en el servidor
 * y registro de cada cambio en la base interna.
 */
class AdminUserManagementTest extends IntegrationTest {

    private static final String NEW_PASSWORD = "Contrasena-Larga-1";

    @Test
    @DisplayName("ADMIN crea un usuario: 201 + Location, sin contraseña en la respuesta, y la cuenta puede iniciar sesión")
    void adminCreatesUser() throws Exception {
        String admin = login("admin1", "Admin1!");
        String username = uniqueUsername();

        MvcResult res = createUser(admin, username, NEW_PASSWORD, "EMPLOYEE")
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith("/api/admin/users/")))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(content().string(not(containsString(NEW_PASSWORD))))
                .andExpect(content().string(not(containsString("password"))))
                .andReturn();

        login(username, NEW_PASSWORD);

        Map<String, Object> event = eventOf(res);
        assertThat(event.get("action")).isEqualTo("USER_CREATE");
        assertThat(event.get("outcome")).isEqualTo("SUCCESS");
        assertThat((String) event.get("detail")).doesNotContain(NEW_PASSWORD);
    }

    @Test
    @DisplayName("EMPLOYEE no puede crear usuarios: 403")
    void employeeCannotCreateUser() throws Exception {
        String employee = login("empleado1", "Empleado1!");
        createUser(employee, uniqueUsername(), NEW_PASSWORD, "ADMIN")
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Sin token no se puede crear un usuario: 401")
    void anonymousCannotCreateUser() throws Exception {
        mvc.perform(post("/api/admin/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(uniqueUsername(), NEW_PASSWORD, "EMPLOYEE")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Datos no válidos (contraseña corta, rol inexistente): 400 sin devolver la contraseña")
    void invalidUserIsRejected() throws Exception {
        String admin = login("admin1", "Admin1!");
        createUser(admin, uniqueUsername(), "corta", "EMPLOYEE")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(content().string(not(containsString("corta"))));
        createUser(admin, uniqueUsername(), NEW_PASSWORD, "ROOT")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Nombre de usuario repetido: 409")
    void duplicateUsernameIsConflict() throws Exception {
        String admin = login("admin1", "Admin1!");
        createUser(admin, "empleado1", NEW_PASSWORD, "EMPLOYEE")
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("ADMIN cambia el rol de un usuario: 200, queda registrado y se aplica en el siguiente login")
    void adminChangesRole() throws Exception {
        String admin = login("admin1", "Admin1!");
        String username = uniqueUsername();
        Long id = createdId(createUser(admin, username, NEW_PASSWORD, "EMPLOYEE").andReturn());

        MvcResult res = changeRole(admin, id, "ANALYST")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ANALYST"))
                .andReturn();

        Map<String, Object> event = eventOf(res);
        assertThat(event.get("action")).isEqualTo("USER_ROLE_CHANGE");
        assertThat(event.get("resource_id")).isEqualTo(id.toString());
        assertThat((String) event.get("detail")).isEqualTo("EMPLOYEE->ANALYST");

        String token = login(username, NEW_PASSWORD);
        getAs(token, "/api/me").andExpect(jsonPath("$.role").value("ANALYST"));
    }

    @Test
    @DisplayName("ANALYST no puede cambiar roles: 403")
    void analystCannotChangeRole() throws Exception {
        String analyst = login("analista1", "Analista1!");
        changeRole(analyst, 1L, "ADMIN").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ADMIN no puede cambiar su propio rol (evita quedarse sin administradores): 409")
    void adminCannotChangeOwnRole() throws Exception {
        String admin = login("admin1", "Admin1!");
        Long ownId = ((Number) JsonPath.read(
                getAs(admin, "/api/me").andReturn().getResponse().getContentAsString(), "$.id")).longValue();
        changeRole(admin, ownId, "EMPLOYEE").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Usuario inexistente: 404")
    void unknownUserIsNotFound() throws Exception {
        String admin = login("admin1", "Admin1!");
        changeRole(admin, 999_999L, "ANALYST").andExpect(status().isNotFound());
    }

    // --- utilidades ---

    private ResultActions createUser(String token, String username, String password, String role) throws Exception {
        return mvc.perform(post("/api/admin/users")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(userJson(username, password, role)));
    }

    private ResultActions changeRole(String token, Long id, String role) throws Exception {
        return mvc.perform(patch("/api/admin/users/{id}/role", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"%s\"}".formatted(role)));
    }

    private static String userJson(String username, String password, String role) {
        return "{\"username\":\"%s\",\"fullName\":\"Cuenta de prueba\",\"password\":\"%s\",\"role\":\"%s\"}"
                .formatted(username, password, role);
    }

    private static String uniqueUsername() {
        return "test_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static Long createdId(MvcResult res) throws Exception {
        return ((Number) JsonPath.read(res.getResponse().getContentAsString(), "$.id")).longValue();
    }

    /** Evento del registro interno asociado a la petición (por su X-Request-Id). */
    private Map<String, Object> eventOf(MvcResult res) {
        UUID requestId = UUID.fromString(res.getResponse().getHeader("X-Request-Id"));
        return auditDb()
                .sql("SELECT * FROM audit_event WHERE request_id = :id")
                .param("id", requestId)
                .query().singleRow();
    }
}
