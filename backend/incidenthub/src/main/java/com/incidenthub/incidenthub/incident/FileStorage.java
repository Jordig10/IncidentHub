package com.incidenthub.incidenthub.incident;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.AesGcmBytesEncryptor;
import org.springframework.stereotype.Component;

/**
 * Única clase que guarda y lee los archivos en disco (R04). Los guarda cifrados con AES-256-GCM:
 * sin la clave no se pueden leer y, si alguien los cambia, no se pueden descifrar.
 * El nombre interno siempre es un UUID creado por el servidor, nunca algo que envíe el usuario.
 */
@Component
public class FileStorage {

    private static final int KEY_BYTES = 32;

    private final Path folder;
    private final AesGcmBytesEncryptor encryptor;

    public FileStorage(@Value("${incidenthub.storage.dir}") Path folder,
                       @Value("${incidenthub.storage.key}") String base64Key) throws IOException {
        this.folder = Files.createDirectories(folder.toAbsolutePath().normalize());
        this.encryptor = AesGcmBytesEncryptor.withSecretKey(new SecretKeySpec(decodeKey(base64Key), "AES")).build();
    }

    /** Si la clave no vale, la aplicación no arranca. El error nunca incluye la clave. */
    private static byte[] decodeKey(String base64Key) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(base64Key);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("STORAGE_KEY debe estar en Base64");
        }
        if (key.length != KEY_BYTES) {
            throw new IllegalStateException("STORAGE_KEY debe tener exactamente 32 bytes (256 bits)");
        }
        return key;
    }

    /** Cifra y guarda el contenido, y devuelve su nombre interno. Si falla a medias, borra lo que haya escrito. */
    public String save(byte[] content) {
        String storedName = UUID.randomUUID().toString();
        try {
            Files.write(pathOf(storedName), encryptor.encrypt(content), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return storedName;
        } catch (IOException e) {
            delete(storedName);
            throw new UncheckedIOException(e);
        }
    }

    /** Lee y descifra. Falla si el archivo se ha modificado o se cifró con otra clave. */
    public byte[] read(String storedName) {
        byte[] encrypted;
        try {
            encrypted = Files.readAllBytes(pathOf(storedName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try {
            return encryptor.decrypt(encrypted);
        } catch (RuntimeException e) {
            throw new UncheckedIOException(new IOException("No se ha podido descifrar el archivo", e));
        }
    }

    public void delete(String storedName) {
        try {
            Files.deleteIfExists(pathOf(storedName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Solo acepta un UUID: así la ruta no puede salir de la carpeta. */
    private Path pathOf(String storedName) {
        return folder.resolve(UUID.fromString(storedName).toString());
    }
}
