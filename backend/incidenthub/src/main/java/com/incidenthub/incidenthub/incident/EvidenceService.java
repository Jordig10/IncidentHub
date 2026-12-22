package com.incidenthub.incidenthub.incident;

import com.incidenthub.incidenthub.audit.AuditAction;
import com.incidenthub.incidenthub.audit.AuditOutcome;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.common.ApiException;
import com.incidenthub.incidenthub.incident.IncidentDtos.EvidenceView;
import com.incidenthub.incidenthub.security.CurrentUser;
import com.incidenthub.incidenthub.user.User;
import com.incidenthub.incidenthub.user.UserRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Archivos de un incidente (R04). El permiso es el mismo que para ver el incidente (IncidentPolicy).
 * El registro interno nunca recibe el nombre original ni el contenido.
 */
@Service
public class EvidenceService {

    private static final int NAME_MAX = 255;

    private final IncidentService incidents;
    private final EvidenceRepository evidences;
    private final FileStorage storage;
    private final UserRepository users;
    private final AuditService audit;

    public EvidenceService(IncidentService incidents, EvidenceRepository evidences, FileStorage storage,
                           UserRepository users, AuditService audit) {
        this.incidents = incidents;
        this.evidences = evidences;
        this.storage = storage;
        this.users = users;
        this.audit = audit;
    }

    /** El archivo llega como Supplier para no leerlo hasta haber comprobado el permiso. */
    public EvidenceView upload(CurrentUser user, Long incidentId, Supplier<MultipartFile> upload) {
        incidents.findVisible(user, incidentId);

        MultipartFile file;
        try {
            file = upload.get();
        } catch (MaxUploadSizeExceededException e) {
            throw reject(user, incidentId, "too_large", HttpStatus.CONTENT_TOO_LARGE,
                    "El archivo supera el máximo de 5 MB");
        } catch (MultipartException e) {
            throw reject(user, incidentId, "malformed", HttpStatus.BAD_REQUEST, "Petición mal formada");
        }
        if (file == null || file.isEmpty()) {
            throw reject(user, incidentId, "missing_or_empty", HttpStatus.BAD_REQUEST,
                    "Falta el archivo o está vacío");
        }
        byte[] content = contentOf(file);
        FileType type = FileType.detect(content).orElseThrow(() -> reject(user, incidentId,
                "type_not_allowed", HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Solo se aceptan archivos PNG, JPEG o PDF"));

        Evidence saved = store(user, incidentId, cleanName(file.getOriginalFilename()), type, content);
        audit.record(AuditAction.EVIDENCE_UPLOAD, AuditOutcome.SUCCESS, user.id(),
                "EVIDENCE", saved.getPublicId().toString(), null);
        String username = users.findById(user.id()).map(User::getUsername).orElse(null);
        return EvidenceView.of(saved, username);
    }

    /** Archivo listo para enviar al cliente. */
    public record Download(String fileName, String contentType, byte[] content) {
    }

    public Download download(CurrentUser user, Long incidentId, UUID publicId) {
        incidents.findVisible(user, incidentId);
        Evidence evidence = evidences.findByPublicIdAndIncidentId(publicId, incidentId).orElseThrow(() -> {
            recordDownload(user, publicId, AuditOutcome.FAILURE, "not_found");
            return new ApiException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        });
        byte[] content;
        try {
            content = storage.read(evidence.getStoredName());
        } catch (UncheckedIOException e) {
            recordDownload(user, publicId, AuditOutcome.FAILURE, "storage_error");
            throw e;
        }
        recordDownload(user, publicId, AuditOutcome.SUCCESS, null);
        String name = FileType.fromContentType(evidence.getContentType()).withExtension(evidence.getOriginalName());
        return new Download(name, evidence.getContentType(), content);
    }

    private void recordDownload(CurrentUser user, UUID publicId, AuditOutcome outcome, String reason) {
        audit.record(AuditAction.EVIDENCE_DOWNLOAD, outcome, user.id(), "EVIDENCE", publicId.toString(), reason);
    }

    /** Guarda primero en disco y después en la base; si la base falla, borra el archivo del disco. */
    private Evidence store(CurrentUser user, Long incidentId, String name, FileType type, byte[] content) {
        String storedName = storage.save(content);
        try {
            return evidences.saveAndFlush(new Evidence(incidentId, user.id(), name, storedName,
                    type.contentType(), content.length, sha256(content)));
        } catch (RuntimeException e) {
            storage.delete(storedName);
            throw e;
        }
    }

    /** Registra el rechazo y devuelve el error para la API. */
    private ApiException reject(CurrentUser user, Long incidentId, String reason, HttpStatus status, String message) {
        audit.record(AuditAction.EVIDENCE_UPLOAD, AuditOutcome.FAILURE, user.id(),
                "INCIDENT", incidentId.toString(), reason);
        return new ApiException(status, message);
    }

    /** Quita la ruta y los caracteres invisibles del nombre, y lo recorta a lo que cabe en la base. */
    private static String cleanName(String original) {
        String name = original == null ? "" : original
                .substring(Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\')) + 1)
                .replaceAll("[\\p{Cc}\\p{Cf}]", "").strip();
        if (name.isEmpty()) {
            return "archivo";
        }
        return name.codePoints().limit(NAME_MAX)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    private static byte[] contentOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
