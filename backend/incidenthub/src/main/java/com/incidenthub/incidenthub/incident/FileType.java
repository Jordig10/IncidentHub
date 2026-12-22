package com.incidenthub.incidenthub.incident;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Tipos de archivo aceptados (R04). Se reconocen por sus primeros bytes, no por el nombre. */
enum FileType {
    PNG("image/png", List.of(".png"), 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A),
    JPEG("image/jpeg", List.of(".jpg", ".jpeg"), 0xFF, 0xD8, 0xFF),
    PDF("application/pdf", List.of(".pdf"), '%', 'P', 'D', 'F', '-');

    private final String contentType;
    private final List<String> extensions;
    private final int[] firstBytes;

    FileType(String contentType, List<String> extensions, int... firstBytes) {
        this.contentType = contentType;
        this.extensions = extensions;
        this.firstBytes = firstBytes;
    }

    /** Tipo real del contenido, o vacío si no es ninguno de los aceptados. */
    static Optional<FileType> detect(byte[] content) {
        return Arrays.stream(values()).filter(type -> type.matches(content)).findFirst();
    }

    static FileType fromContentType(String contentType) {
        return Arrays.stream(values()).filter(type -> type.contentType.equals(contentType)).findFirst().orElseThrow();
    }

    /** Añade la extensión correcta si el nombre no la tiene: "foto.exe" pasa a "foto.exe.png". */
    String withExtension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return extensions.stream().anyMatch(lower::endsWith) ? fileName : fileName + extensions.getFirst();
    }

    String contentType() {
        return contentType;
    }

    private boolean matches(byte[] content) {
        if (content.length < firstBytes.length) {
            return false;
        }
        for (int i = 0; i < firstBytes.length; i++) {
            if ((content[i] & 0xFF) != firstBytes[i]) {
                return false;
            }
        }
        return true;
    }
}
