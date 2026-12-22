package com.incidenthub.incidenthub.incident;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Única clase que guarda y lee los archivos en disco (R04). El cifrado se añadirá aquí.
 * El nombre interno siempre es un UUID creado por el servidor, nunca algo que envíe el usuario.
 */
@Component
public class FileStorage {

    private final Path folder;

    public FileStorage(@Value("${incidenthub.storage.dir}") Path folder) throws IOException {
        this.folder = Files.createDirectories(folder.toAbsolutePath().normalize());
    }

    /** Guarda el contenido y devuelve su nombre interno. Si falla a medias, borra lo que haya escrito. */
    public String save(byte[] content) {
        String storedName = UUID.randomUUID().toString();
        try {
            Files.write(pathOf(storedName), content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return storedName;
        } catch (IOException e) {
            delete(storedName);
            throw new UncheckedIOException(e);
        }
    }

    public byte[] read(String storedName) {
        try {
            return Files.readAllBytes(pathOf(storedName));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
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
