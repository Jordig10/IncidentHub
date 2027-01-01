package com.incidenthub.incidenthub.incident;

import com.incidenthub.incidenthub.incident.IncidentDtos.ChangeStatusRequest;
import com.incidenthub.incidenthub.incident.IncidentDtos.CommentRequest;
import com.incidenthub.incidenthub.incident.IncidentDtos.CommentView;
import com.incidenthub.incidenthub.incident.IncidentDtos.CreateIncidentRequest;
import com.incidenthub.incidenthub.incident.IncidentDtos.IncidentDetail;
import com.incidenthub.incidenthub.incident.IncidentDtos.IncidentSummary;
import com.incidenthub.incidenthub.security.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * R02/R03. El rol se comprueba aquí (@PreAuthorize); el permiso sobre cada incidente, en IncidentService.
 * Contrato en docs/contrato-api.md.
 */
@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService service;

    public IncidentController(IncidentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ANALYST')")
    public ResponseEntity<IncidentDetail> create(@AuthenticationPrincipal Jwt jwt,
                                                 @Valid @RequestBody CreateIncidentRequest request) {
        IncidentDetail created = service.create(CurrentUser.from(jwt), request);
        return ResponseEntity.created(URI.create("/api/incidents/" + created.id())).body(created);
    }

    @GetMapping
    public List<IncidentSummary> list(@AuthenticationPrincipal Jwt jwt,
                                      @RequestParam(required = false) IncidentStatus status) {
        return service.list(CurrentUser.from(jwt), status);
    }

    @GetMapping("/{id}")
    public IncidentDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(CurrentUser.from(jwt), id);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('ANALYST')")
    public IncidentDetail assignToMe(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.assignToMe(CurrentUser.from(jwt), id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ANALYST')")
    public IncidentDetail changeStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                       @Valid @RequestBody ChangeStatusRequest request) {
        return service.changeStatus(CurrentUser.from(jwt), id, request.status());
    }

    @PostMapping("/{id}/comments")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ANALYST')")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentView comment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @Valid @RequestBody CommentRequest request) {
        return service.addComment(CurrentUser.from(jwt), id, request.body());
    }
}
