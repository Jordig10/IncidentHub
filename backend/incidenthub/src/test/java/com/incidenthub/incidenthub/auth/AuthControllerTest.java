package com.incidenthub.incidenthub.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incidenthub.incidenthub.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/** R01 · Contrato HTTP de login, logout y perfil, y registro en la base interna. */
class AuthControllerTest extends IntegrationTest {

    private MvcResult postLogin(String json) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json))
                .andReturn();
    }

    @Test
    @DisplayName("Login válido: 200 con token y perfil, sin hash de contraseña")
    void loginOk() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"empleado1\",\"password\":\"Empleado1!\"}"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.username").value("empleado1"))
                .andExpect(jsonPath("$.user.role").value("EMPLOYEE"))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("$2y$"))));
    }

    @Test
    @DisplayName("Login fallido: 401 genérico y evento LOGIN/FAILURE en la base interna sin la contraseña")
    void loginFailedIsAudited() throws Exception {
        MvcResult res = postLogin("{\"username\":\"empleado1\",\"password\":\"incorrecta-123\"}");

        assertThat(res.getResponse().getStatus()).isEqualTo(401);
        assertThat(res.getResponse().getContentAsString()).contains(AuthService.BAD_CREDENTIALS);
        UUID requestId = UUID.fromString(res.getResponse().getHeader("X-Request-Id"));

        Map<String, Object> event = auditDb()
                .sql("SELECT * FROM audit_event WHERE request_id = :id")
                .param("id", requestId)
                .query().singleRow();
        assertThat(event.get("action")).isEqualTo("LOGIN");
        assertThat(event.get("outcome")).isEqualTo("FAILURE");
        assertThat(event.get("occurred_at")).isNotNull();
        assertThat(event.get("actor_id")).isNotNull();
        assertThat(event.get("resource_type")).isEqualTo("USER");
        // Nunca se guarda la contraseña ni nada parecido
        assertThat(event.values().toString()).doesNotContain("incorrecta-123");
    }

    @Test
    @DisplayName("Usuario inexistente: mismo 401 y mismo mensaje (no revela si existe)")
    void unknownUser() throws Exception {
        MvcResult res = postLogin("{\"username\":\"noexiste\",\"password\":\"loquesea\"}");
        assertThat(res.getResponse().getStatus()).isEqualTo(401);
        assertThat(res.getResponse().getContentAsString()).contains(AuthService.BAD_CREDENTIALS);
    }

    @Test
    @DisplayName("Datos inválidos: 400 con errores por campo")
    void loginValidation() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    @DisplayName("/api/me: 401 sin token, 401 con token manipulado, 200 con token válido")
    void me() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());

        String token = login("analista1", "Analista1!");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";
        mvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, bearer(tampered)))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("analista1"))
                .andExpect(jsonPath("$.role").value("ANALYST"));
    }

    @Test
    @DisplayName("Logout: 204 y el mismo token deja de ser válido")
    void logoutRevokesToken() throws Exception {
        String token = login("empleado2", "Empleado2!");
        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }
}
