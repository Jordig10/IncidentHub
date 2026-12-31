package com.incidenthub.incidenthub.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incidenthub.incidenthub.audit.AuditDataSourceConfig;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.util.FileSystemUtils;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Base de los tests de integración: arranca la aplicación completa contra un PostgreSQL real
 * (Testcontainers) inicializado con los MISMOS scripts de db/ que usa docker compose.
 * Así se prueban las dos bases, los usuarios SQL separados y los datos ficticios.
 * Todas las credenciales son aleatorias y solo existen durante la ejecución.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTest {

    private static final String APP_PW = UUID.randomUUID().toString();
    private static final String LOG_PW = UUID.randomUUID().toString();

    /** Contenedor compartido por todas las clases de test (se arranca una sola vez). */
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6-alpine")
            .withEnv("APP_DB_PASSWORD", APP_PW)
            .withEnv("LOG_DB_PASSWORD", LOG_PW)
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("../../db").toAbsolutePath().normalize(), 0755),
                    "/docker-entrypoint-initdb.d/");

    /** Carpeta temporal para los archivos subidos en los tests; se borra al terminar. */
    protected static final Path STORAGE;

    static {
        POSTGRES.start();
        try {
            STORAGE = Files.createTempDirectory("incidenthub-test-");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> FileSystemUtils.deleteRecursively(STORAGE.toFile())));
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String base = "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432) + "/";
        r.add("spring.datasource.url", () -> base + "incidenthub_app");
        r.add("spring.datasource.password", () -> APP_PW);
        r.add("incidenthub.audit.datasource.url", () -> base + "incidenthub_log");
        r.add("incidenthub.audit.datasource.password", () -> LOG_PW);
        r.add("incidenthub.storage.dir", STORAGE::toString);
        byte[] storageKey = new byte[32];
        new SecureRandom().nextBytes(storageKey);
        r.add("incidenthub.storage.key", () -> Base64.getEncoder().encodeToString(storageKey));
        byte[] secret = new byte[48];
        new SecureRandom().nextBytes(secret);
        r.add("incidenthub.jwt.secret", () -> Base64.getEncoder().encodeToString(secret));
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    @Qualifier(AuditDataSourceConfig.QUALIFIER)
    private DataSource auditDataSource;

    /** Acceso de solo lectura a la base interna para comprobar lo registrado. */
    protected JdbcClient auditDb() {
        return JdbcClient.create(auditDataSource);
    }

    /** Inicia sesión con una cuenta de db/app/02-seed.sql y devuelve el access token. */
    protected String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    /** GET autenticado con el token indicado. */
    protected ResultActions getAs(String token, String url) throws Exception {
        return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    /** POST con cuerpo JSON y el token indicado. */
    protected ResultActions postAs(String token, String url, String json) throws Exception {
        return mvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** PATCH con cuerpo JSON y el token indicado. */
    protected ResultActions patchAs(String token, String url, String json) throws Exception {
        return mvc.perform(patch(url).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Evento de la base interna generado por una petición, buscado por su cabecera X-Request-Id. */
    protected Map<String, Object> auditEventFor(MvcResult res) {
        UUID requestId = UUID.fromString(res.getResponse().getHeader("X-Request-Id"));
        return auditDb().sql("SELECT * FROM audit_event WHERE request_id = :id")
                .param("id", requestId)
                .query().singleRow();
    }
}
