package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incidenthub.incidenthub.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * R04 · Subir y descargar archivos de un incidente: permisos, tipos aceptados, disco y registro interno.
 * El límite de 5 MB se prueba en EvidenceSizeLimitTest, porque MockMvc no lo aplica.
 */
class EvidenceApiTest extends IntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
    private static final byte[] PDF = "%PDF-1.7 contenido ficticio".getBytes(StandardCharsets.US_ASCII);

    private String empleado1;
    private String empleado2;
    private String analista;
    private String admin;
    /** Incidente de empleado1, nuevo en cada test. */
    private long incidentId;

    @BeforeEach
    void prepare() throws Exception {
        empleado1 = login("empleado1", "Empleado1!");
        empleado2 = login("empleado2", "Empleado2!");
        analista = login("analista1", "Analista1!");
        admin = login("admin1", "Admin1!");
        incidentId = createIncident(empleado1);
    }

    private long createIncident(String token) throws Exception {
        String body = postAs(token, "/api/incidents", """
                {"title":"Correo sospechoso","description":"Adjunto captura",
                 "affectedAsset":"Correo","severity":"LOW"}""")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private static String url(long incident) {
        return "/api/incidents/" + incident + "/evidences";
    }

    private ResultActions upload(String token, long incident, String name, byte[] data) throws Exception {
        // El tipo que declara el cliente es siempre falso: el servidor no debe fiarse de él.
        return mvc.perform(multipart(url(incident))
                .file(new MockMultipartFile("file", name, "text/html", data))
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private String uploadedId(String name, byte[] data) throws Exception {
        String body = upload(empleado1, incidentId, name, data)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private static Set<String> storedFiles() throws IOException {
        try (Stream<Path> files = Files.list(STORAGE)) {
            return files.map(f -> f.getFileName().toString()).collect(Collectors.toSet());
        }
    }

    private void assertAudit(MvcResult res, String action, String outcome, String detail) {
        Map<String, Object> event = auditEventFor(res);
        assertThat(event).containsEntry("action", action).containsEntry("outcome", outcome);
        if (detail != null) {
            assertThat(event).containsEntry("detail", detail);
        }
        assertThat(event.toString()).doesNotContain("captura");
    }

    // ---------- Subir ----------

    @Test
    @DisplayName("El empleado sube un archivo a su incidente: 201, nombre interno UUID en disco y queda registrado")
    void ownerUploads() throws Exception {
        Set<String> before = storedFiles();
        MvcResult res = upload(empleado1, incidentId, "captura.png", PNG)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith(url(incidentId) + "/")))
                .andExpect(jsonPath("$.fileName").value("captura.png"))
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.sizeBytes").value(PNG.length))
                .andExpect(jsonPath("$.uploaderUsername").value("empleado1"))
                .andExpect(jsonPath("$.uploadedAt").exists())
                .andExpect(jsonPath("$.length()").value(6))
                .andReturn();

        Set<String> added = storedFiles();
        added.removeAll(before);
        assertThat(added).hasSize(1);
        String storedName = added.iterator().next();
        assertThat(UUID.fromString(storedName)).isNotNull();
        assertThat(res.getResponse().getContentAsString()).doesNotContain(storedName);
        assertAudit(res, "EVIDENCE_UPLOAD", "SUCCESS", null);
    }

    @Test
    @DisplayName("Un analista sube JPEG y PDF; el tipo sale del contenido, no del nombre")
    void analystUploadsJpegAndPdf() throws Exception {
        upload(analista, incidentId, "captura.jpg", JPEG)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.contentType").value("image/jpeg"));
        upload(analista, incidentId, "captura.png", PDF)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.contentType").value("application/pdf"));
    }

    @Test
    @DisplayName("La ruta que venga en el nombre del archivo se descarta")
    void pathInNameIsRemoved() throws Exception {
        upload(empleado1, incidentId, "../../etc/captura.png", PNG)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fileName").value("captura.png"));
        upload(empleado1, incidentId, "C:\\temp\\captura.png", PNG)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fileName").value("captura.png"));
    }

    @Test
    @DisplayName("Subir sin permiso: 403 (empleado ajeno y administrador), nada en disco y ACCESS_DENIED")
    void uploadForbidden() throws Exception {
        Set<String> before = storedFiles();
        for (String token : new String[] {empleado2, admin}) {
            MvcResult res = upload(token, incidentId, "captura.png", PNG)
                    .andExpect(status().isForbidden()).andReturn();
            assertAudit(res, "ACCESS_DENIED", "DENIED", "POST " + url(incidentId));
        }
        assertThat(storedFiles()).isEqualTo(before);
    }

    @Test
    @DisplayName("Subir sin token: 401; a un incidente que no existe: 404")
    void uploadWithoutTokenOrIncident() throws Exception {
        mvc.perform(multipart(url(incidentId)).file(new MockMultipartFile("file", PNG)))
                .andExpect(status().isUnauthorized());
        upload(analista, 999999, "captura.png", PNG).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Contenido no permitido aunque el nombre diga .png: 415, nada en disco y registrado")
    void typeNotAllowed() throws Exception {
        Set<String> before = storedFiles();
        MvcResult res = upload(empleado1, incidentId, "captura.png", "<script>alert(1)</script>".getBytes())
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Solo se aceptan archivos PNG, JPEG o PDF"))
                .andReturn();
        assertAudit(res, "EVIDENCE_UPLOAD", "FAILURE", "type_not_allowed");
        assertThat(storedFiles()).isEqualTo(before);
    }

    @Test
    @DisplayName("Sin archivo o con un archivo vacío: 400 y registrado")
    void missingOrEmptyFile() throws Exception {
        MvcResult empty = upload(empleado1, incidentId, "captura.png", new byte[0])
                .andExpect(status().isBadRequest()).andReturn();
        assertAudit(empty, "EVIDENCE_UPLOAD", "FAILURE", "missing_or_empty");

        MvcResult missing = postAs(empleado1, url(incidentId), "{}")
                .andExpect(status().isBadRequest()).andReturn();
        assertAudit(missing, "EVIDENCE_UPLOAD", "FAILURE", "missing_or_empty");
    }

    // ---------- Descargar ----------

    @Test
    @DisplayName("Empleado titular y analista descargan el mismo contenido, siempre como adjunto, y queda registrado")
    void download() throws Exception {
        String id = uploadedId("captura.pdf", PDF);
        for (String token : new String[] {empleado1, analista}) {
            MvcResult res = getAs(token, url(incidentId) + "/" + id)
                    .andExpect(status().isOk())
                    .andExpect(content().bytes(PDF))
                    .andExpect(header().string("Content-Type", "application/pdf"))
                    .andExpect(header().string("Content-Disposition", startsWith("attachment;")))
                    .andExpect(header().string("Content-Disposition", containsString("captura.pdf")))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andReturn();
            assertAudit(res, "EVIDENCE_DOWNLOAD", "SUCCESS", null);
        }
    }

    @Test
    @DisplayName("Si la extensión no coincide con el contenido, se descarga con la extensión correcta")
    void downloadFixesExtension() throws Exception {
        String id = uploadedId("captura.exe", PNG);
        getAs(empleado1, url(incidentId) + "/" + id)
                .andExpect(header().string("Content-Disposition", containsString("captura.exe.png")));
    }

    @Test
    @DisplayName("Descargar sin permiso: 403 (empleado ajeno y administrador) y ACCESS_DENIED; sin token: 401")
    void downloadForbidden() throws Exception {
        String target = url(incidentId) + "/" + uploadedId("captura.png", PNG);
        for (String token : new String[] {empleado2, admin}) {
            MvcResult res = getAs(token, target).andExpect(status().isForbidden()).andReturn();
            assertAudit(res, "ACCESS_DENIED", "DENIED", "GET " + target);
        }
        mvc.perform(get(target))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un archivo de otro incidente no se puede descargar cambiando la URL: 404 y registrado")
    void evidenceOfAnotherIncident() throws Exception {
        String id = uploadedId("captura.png", PNG);
        long other = createIncident(empleado2);
        MvcResult res = getAs(empleado2, url(other) + "/" + id).andExpect(status().isNotFound()).andReturn();
        assertAudit(res, "EVIDENCE_DOWNLOAD", "FAILURE", "not_found");
    }

    // ---------- Cifrado en disco ----------

    /** Ruta en el disco del único archivo guardado desde que se tomó la lista "before". */
    private Path storedPathAfter(Set<String> before) throws IOException {
        Set<String> added = storedFiles();
        added.removeAll(before);
        assertThat(added).hasSize(1);
        return STORAGE.resolve(added.iterator().next());
    }

    @Test
    @DisplayName("Un archivo cifrado en el disco se descarga igual que el original")
    void encryptedFileIsDownloadedAsOriginal() throws Exception {
        Set<String> before = storedFiles();
        String id = uploadedId("captura.pdf", PDF);

        assertThat(Files.readAllBytes(storedPathAfter(before))).as("contenido en el disco").isNotEqualTo(PDF);
        getAs(empleado1, url(incidentId) + "/" + id)
                .andExpect(status().isOk())
                .andExpect(content().bytes(PDF));
    }

    @Test
    @DisplayName("Si alguien cambia el archivo en el disco, no se descarga y queda como FAILURE en el registro")
    void modifiedFileIsNotDownloaded() throws Exception {
        Set<String> before = storedFiles();
        String id = uploadedId("captura.pdf", PDF);
        Path stored = storedPathAfter(before);
        byte[] modified = Files.readAllBytes(stored);
        modified[modified.length - 1] ^= 1;
        Files.write(stored, modified);

        MvcResult res = getAs(empleado1, url(incidentId) + "/" + id)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error interno"))
                .andReturn();
        assertAudit(res, "EVIDENCE_DOWNLOAD", "FAILURE", null);
    }

    // ---------- Lista en el incidente ----------

    @Test
    @DisplayName("Al abrir el incidente se ven sus archivos, sin nombre interno ni ruta")
    void incidentListsEvidences() throws Exception {
        String id = uploadedId("captura.png", PNG);
        getAs(empleado1, "/api/incidents/" + incidentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evidences.length()").value(1))
                .andExpect(jsonPath("$.evidences[0].length()").value(6))
                .andExpect(jsonPath("$.evidences[0].id").value(id))
                .andExpect(jsonPath("$.evidences[0].fileName").value("captura.png"))
                .andExpect(jsonPath("$.evidences[0].contentType").value("image/png"))
                .andExpect(jsonPath("$.evidences[0].sizeBytes").value(PNG.length))
                .andExpect(jsonPath("$.evidences[0].uploaderUsername").value("empleado1"))
                .andExpect(jsonPath("$.evidences[0].uploadedAt").exists())
                .andExpect(content().string(not(containsString("storedName"))));
    }
}
