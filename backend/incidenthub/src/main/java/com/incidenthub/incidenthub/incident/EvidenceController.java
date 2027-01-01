package com.incidenthub.incidenthub.incident;

import com.incidenthub.incidenthub.incident.IncidentDtos.EvidenceView;
import com.incidenthub.incidenthub.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.util.WebUtils;

/** R04 · Archivos de un incidente. El administrador no puede subir ni descargar. Contrato en docs/contrato-api.md. */
@RestController
@RequestMapping("/api/incidents/{incidentId}/evidences")
@PreAuthorize("hasAnyRole('EMPLOYEE', 'ANALYST')")
public class EvidenceController {

    private final EvidenceService service;

    public EvidenceController(EvidenceService service) {
        this.service = service;
    }

    /** El archivo va en el campo "file" de un formulario multipart. */
    @PostMapping
    public ResponseEntity<EvidenceView> upload(@AuthenticationPrincipal Jwt jwt, @PathVariable Long incidentId,
                                               HttpServletRequest request) {
        EvidenceView created = service.upload(CurrentUser.from(jwt), incidentId, () -> fileOf(request));
        return ResponseEntity.created(URI.create("/api/incidents/" + incidentId + "/evidences/" + created.id()))
                .body(created);
    }

    /** Siempre como adjunto: el navegador lo descarga y nunca lo abre. */
    @GetMapping("/{evidenceId}")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt, @PathVariable Long incidentId,
                                           @PathVariable UUID evidenceId) {
        EvidenceService.Download file = service.download(CurrentUser.from(jwt), incidentId, evidenceId);
        ContentDisposition attachment = ContentDisposition.attachment()
                .filename(file.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.content());
    }

    /** Archivo del formulario, o null si la petición no es multipart o no lo trae. */
    private static MultipartFile fileOf(HttpServletRequest request) {
        MultipartHttpServletRequest form = WebUtils.getNativeRequest(request, MultipartHttpServletRequest.class);
        return form == null ? null : form.getFile("file");
    }
}
