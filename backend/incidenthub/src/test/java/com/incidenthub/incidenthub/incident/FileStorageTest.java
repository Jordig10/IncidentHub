package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Test unitario de la clase que guarda los archivos, con una carpeta temporal. */
class FileStorageTest {

    /** Clave de prueba: 32 bytes a cero en Base64. */
    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

    @TempDir
    Path folder;

    @Test
    @DisplayName("Guarda con nombre UUID, lee el mismo contenido y borra")
    void saveReadDelete() throws Exception {
        FileStorage storage = new FileStorage(folder, KEY);
        String name = storage.save(new byte[] {1, 2, 3});

        assertThat(UUID.fromString(name)).isNotNull();
        assertThat(folder.toFile().list()).containsExactly(name);
        assertThat(storage.read(name)).containsExactly(1, 2, 3);

        storage.delete(name);
        assertThat(folder).isEmptyDirectory();
    }

    @Test
    @DisplayName("Un nombre que no es UUID se rechaza: no se puede salir de la carpeta")
    void rejectsPaths() throws Exception {
        FileStorage storage = new FileStorage(folder, KEY);
        assertThatThrownBy(() -> storage.read("../secreto.txt")).isInstanceOf(IllegalArgumentException.class);
    }
}
