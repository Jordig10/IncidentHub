package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Test unitario del reconocimiento de tipos por contenido. */
class FileTypeTest {

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    @Test
    @DisplayName("Reconoce PNG, JPEG y PDF por sus primeros bytes")
    void detectsAllowedTypes() {
        assertThat(FileType.detect(bytes("\u0089PNG\r\n\u001a\nresto"))).contains(FileType.PNG);
        assertThat(FileType.detect(bytes("\u00ff\u00d8\u00ffresto"))).contains(FileType.JPEG);
        assertThat(FileType.detect(bytes("%PDF-1.7"))).contains(FileType.PDF);
    }

    @Test
    @DisplayName("Rechaza otros contenidos y los que se quedan cortos")
    void rejectsOtherContent() {
        for (String content : new String[] {"", "%PDF", "GIF89a", "MZ programa", "<svg></svg>", " %PDF-1.7"}) {
            assertThat(FileType.detect(bytes(content))).as(content).isEmpty();
        }
    }

    @Test
    @DisplayName("Solo añade la extensión si falta la correcta")
    void addsExtensionOnlyIfNeeded() {
        assertThat(FileType.JPEG.withExtension("Foto.JPEG")).isEqualTo("Foto.JPEG");
        assertThat(FileType.PDF.withExtension("informe.html")).isEqualTo("informe.html.pdf");
    }
}
