package com.incidenthub.incidenthub.incident;

import com.incidenthub.incidenthub.audit.AuditAction;
import com.incidenthub.incidenthub.audit.AuditOutcome;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.common.ApiException;
import com.incidenthub.incidenthub.incident.IncidentDtos.CommentView;
import com.incidenthub.incidenthub.incident.IncidentDtos.CreateIncidentRequest;
import com.incidenthub.incidenthub.incident.IncidentDtos.EvidenceView;
import com.incidenthub.incidenthub.incident.IncidentDtos.HistoryEntry;
import com.incidenthub.incidenthub.incident.IncidentDtos.IncidentDetail;
import com.incidenthub.incidenthub.incident.IncidentDtos.IncidentSummary;
import com.incidenthub.incidenthub.security.CurrentUser;
import com.incidenthub.incidenthub.user.Role;
import com.incidenthub.incidenthub.user.User;
import com.incidenthub.incidenthub.user.UserRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio de incidentes. Además del rol (comprobado en el controlador), aquí se comprueba
 * el permiso sobre CADA incidente con IncidentPolicy: un empleado solo accede a los que ha reportado
 * él (E2) y solo el analista asignado cambia su estado.
 */
@Service
public class IncidentService {

    static final String NOT_FOUND = "Incidente no encontrado";

    private final IncidentRepository incidents;
    private final StatusChangeRepository history;
    private final CommentRepository comments;
    private final EvidenceRepository evidences;
    private final UserRepository users;
    private final AuditService audit;

    public IncidentService(IncidentRepository incidents, StatusChangeRepository history,
                           CommentRepository comments, EvidenceRepository evidences,
                           UserRepository users, AuditService audit) {
        this.incidents = incidents;
        this.history = history;
        this.comments = comments;
        this.evidences = evidences;
        this.users = users;
        this.audit = audit;
    }

    @Transactional
    public IncidentDetail create(CurrentUser user, CreateIncidentRequest req) {
        Incident incident = incidents.save(new Incident(
                req.title().strip(), req.description().strip(), req.affectedAsset().strip(),
                req.severity(), user.id()));
        history.save(new StatusChange(incident.getId(), null, IncidentStatus.REPORTED, user.id()));
        audit.record(AuditAction.INCIDENT_CREATE, AuditOutcome.SUCCESS, user.id(),
                "INCIDENT", incident.getId().toString(), null);
        return detail(incident);
    }

    @Transactional(readOnly = true)
    public List<IncidentSummary> list(CurrentUser user, IncidentStatus status) {
        List<Incident> found;
        if (user.is(Role.EMPLOYEE)) {
            found = status == null
                    ? incidents.findByReporterIdOrderByIdDesc(user.id())
                    : incidents.findByReporterIdAndStatusOrderByIdDesc(user.id(), status);
        } else {
            found = status == null ? incidents.findAllByOrderByIdDesc() : incidents.findByStatusOrderByIdDesc(status);
        }
        Map<Long, String> names = usernames(found.stream()
                .flatMap(i -> Stream.of(i.getReporterId(), i.getAssigneeId())).toList());
        return found.stream().map(i -> new IncidentSummary(
                i.getId(), i.getTitle(), i.getSeverity(), i.getStatus(),
                names.get(i.getReporterId()), names.get(i.getAssigneeId()),
                i.getCreatedAt(), i.getUpdatedAt())).toList();
    }

    @Transactional(readOnly = true)
    public IncidentDetail get(CurrentUser user, Long id) {
        return detail(findVisible(user, id));
    }

    @Transactional
    public IncidentDetail assignToMe(CurrentUser analyst, Long id) {
        Incident incident = findVisible(analyst, id);
        incident.assignTo(analyst.id());
        audit.record(AuditAction.INCIDENT_ASSIGN, AuditOutcome.SUCCESS, analyst.id(),
                "INCIDENT", id.toString(), null);
        return detail(incident);
    }

    @Transactional
    public IncidentDetail changeStatus(CurrentUser analyst, Long id, IncidentStatus target) {
        Incident incident = findVisible(analyst, id);
        IncidentPolicy.checkCanChangeStatus(analyst, incident);
        IncidentStatus from = incident.getStatus();
        String transition = from + "->" + target;

        if (!from.canTransitionTo(target)) {
            audit.record(AuditAction.INCIDENT_STATUS_CHANGE, AuditOutcome.FAILURE, analyst.id(),
                    "INCIDENT", id.toString(), transition);
            throw new ApiException(HttpStatus.CONFLICT, "Transición de estado no permitida: " + transition);
        }
        incident.changeStatus(target);
        history.save(new StatusChange(id, from, target, analyst.id()));
        audit.record(AuditAction.INCIDENT_STATUS_CHANGE, AuditOutcome.SUCCESS, analyst.id(),
                "INCIDENT", id.toString(), transition);
        return detail(incident);
    }

    @Transactional
    public CommentView addComment(CurrentUser user, Long id, String body) {
        Incident incident = findVisible(user, id);
        Comment saved = comments.save(new Comment(incident.getId(), user.id(), body.strip()));
        return new CommentView(saved.getId(), usernames(List.of(user.id())).get(user.id()),
                saved.getBody(), saved.getCreatedAt());
    }

    /**
     * Devuelve el incidente si el usuario puede verlo: 404 si no existe y 403 (registrado como
     * ACCESS_DENIED) si es de otro empleado.
     */
    public Incident findVisible(CurrentUser user, Long id) {
        Incident incident = incidents.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, NOT_FOUND));
        IncidentPolicy.checkCanView(user, incident);
        return incident;
    }

    private IncidentDetail detail(Incident i) {
        List<StatusChange> changes = history.findByIncidentIdOrderByIdAsc(i.getId());
        List<Comment> notes = comments.findByIncidentIdOrderByIdAsc(i.getId());
        List<Evidence> files = evidences.findByIncidentIdOrderByIdAsc(i.getId());

        Set<Long> ids = new HashSet<>();
        ids.add(i.getReporterId());
        ids.add(i.getAssigneeId());
        changes.forEach(c -> ids.add(c.getChangedBy()));
        notes.forEach(c -> ids.add(c.getAuthorId()));
        files.forEach(f -> ids.add(f.getUploadedBy()));
        Map<Long, String> names = usernames(ids);

        return new IncidentDetail(i.getId(), i.getTitle(), i.getDescription(), i.getAffectedAsset(),
                i.getSeverity(), i.getStatus(), names.get(i.getReporterId()), names.get(i.getAssigneeId()),
                i.getCreatedAt(), i.getUpdatedAt(),
                changes.stream().map(c -> new HistoryEntry(c.getFromStatus(), c.getToStatus(),
                        names.get(c.getChangedBy()), c.getChangedAt())).toList(),
                notes.stream().map(c -> new CommentView(c.getId(), names.get(c.getAuthorId()),
                        c.getBody(), c.getCreatedAt())).toList(),
                files.stream().map(f -> EvidenceView.of(f, names.get(f.getUploadedBy()))).toList());
    }

    private Map<Long, String> usernames(Collection<Long> ids) {
        List<Long> nonNull = ids.stream().filter(Objects::nonNull).distinct().toList();
        return users.findAllById(nonNull).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
    }
}
