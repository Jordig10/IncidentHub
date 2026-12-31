package com.incidenthub.incidenthub.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * R04 · Cifrado de los archivos en disco. Crea FileStorage con su configuración, sin base de datos.
 * La descarga y los archivos modificados se prueban en EvidenceApiTest.
 */
class FileEncryptionTest {

    private static final byte[] ORIGINAL = "%PDF-1.7 contenido ficticio".getBytes(StandardCharsets.US_ASCII);

    @TempDir
    Path folder;

    @Test
    @DisplayName("El archivo guardado en el disco no es igual que el original ni lo contiene")
    void fileOnDiskIsEncrypted() {
        storageWithKey(randomKey()).run(context -> {
            String name = context.getBean(FileStorage.class).save(ORIGINAL);

            byte[] onDisk = Files.readAllBytes(folder.resolve(name));
            assertThat(new String(onDisk, StandardCharsets.ISO_8859_1)).doesNotContain("contenido ficticio");
        });
    }

    @Test
    @DisplayName("Con otra clave no se puede leer el archivo")
    void anotherKeyCannotRead() {
        storageWithKey(randomKey()).run(first -> {
            String name = first.getBean(FileStorage.class).save(ORIGINAL);

            storageWithKey(randomKey()).run(second -> {
                FileStorage storage = second.getBean(FileStorage.class);
                assertThat(folder.resolve(name)).exists();
                assertThat(catchThrowable(() -> storage.read(name)))
                        .as("leer con otra clave tiene que fallar").isNotNull();
            });
        });
    }

    private ApplicationContextRunner storageWithKey(String key) {
        return new ApplicationContextRunner()
                .withBean(FileStorage.class)
                .withPropertyValues("incidenthub.storage.dir=" + folder, "incidenthub.storage.key=" + key);
    }

    /** Clave AES de 256 bits, nueva en cada llamada. */
    private static String randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
