package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;

import com.incidenthub.incidenthub.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** R04 · Límite de 5 MB, con el servidor web real (es quien corta los archivos demasiado grandes). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EvidenceSizeLimitTest extends IntegrationTest {

    private static final int MAX = 5 * 1024 * 1024;

    @LocalServerPort
    private int port;

    /** Sube un PNG del tamaño indicado al incidente 1 (de empleado1). */
    private ResponseEntity<String> upload(String token, int size) {
        byte[] data = new byte[size];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
        System.arraycopy(signature, 0, data, 0, signature.length);
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return "grande.png";
            }
        });
        return RestClient.create("http://localhost:" + port).post().uri("/api/incidents/1/evidences")
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                .retrieve().onStatus(s -> s.isError(), (req, res) -> { })
                .toEntity(String.class);
    }

    @Test
    @DisplayName("5 MB justos se aceptan")
    void exactlyMaxIsAccepted() throws Exception {
        assertThat(upload(login("empleado1", "Empleado1!"), MAX).getStatusCode().value()).isEqualTo(201);
    }

    @Test
    @DisplayName("Más de 5 MB: 413 con mensaje claro, nada en disco y registrado")
    void tooLargeIsRejected() throws Exception {
        String token = login("empleado1", "Empleado1!");
        String[] before = STORAGE.toFile().list();
        for (int size : new int[] {MAX + 1, 2 * MAX}) {
            ResponseEntity<String> res = upload(token, size);
            assertThat(res.getStatusCode().value()).isEqualTo(413);
            assertThat((String) JsonPath.read(res.getBody(), "$.message"))
                    .isEqualTo("El archivo supera el máximo de 5 MB");
            assertThat(auditDb().sql("SELECT action || ' ' || outcome || ' ' || detail FROM audit_event WHERE request_id = :id")
                    .param("id", UUID.fromString(res.getHeaders().getFirst("X-Request-Id")))
                    .query(String.class).single()).isEqualTo("EVIDENCE_UPLOAD FAILURE too_large");
        }
        assertThat(Arrays.asList(STORAGE.toFile().list())).containsExactlyInAnyOrder(before);
    }

    @Test
    @DisplayName("Sin permiso sobre el incidente: 403 aunque el archivo sea demasiado grande")
    void permissionIsCheckedBeforeSize() throws Exception {
        assertThat(upload(login("empleado2", "Empleado2!"), MAX + 1).getStatusCode().value()).isEqualTo(403);
    }
}
