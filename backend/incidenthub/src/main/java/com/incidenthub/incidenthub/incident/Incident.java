package com.incidenthub.incidenthub.incident;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Recurso principal del negocio (R02). Vinculado a su reportante (titular) y a su analista (gestor). */
@Entity
@Table(name = "incidents")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(name = "affected_asset", nullable = false, length = 120)
    private String affectedAsset;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentStatus status = IncidentStatus.REPORTED;

    @Column(name = "reporter_id", nullable = false, updatable = false)
    private Long reporterId;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Incident() {
    }

    public Incident(String title, String description, String affectedAsset, Severity severity, Long reporterId) {
        this.title = title;
        this.description = description;
        this.affectedAsset = affectedAsset;
        this.severity = severity;
        this.reporterId = reporterId;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /** Cambia el estado solo si la transición está permitida. */
    public void changeStatus(IncidentStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(status + "->" + target);
        }
        this.status = target;
        this.updatedAt = Instant.now();
    }

    public void assignTo(Long analystId) {
        this.assigneeId = analystId;
        this.updatedAt = Instant.now();
    }

    public boolean isReportedBy(Long userId) {
        return reporterId.equals(userId);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getAffectedAsset() { return affectedAsset; }
    public Severity getSeverity() { return severity; }
    public IncidentStatus getStatus() { return status; }
    public Long getReporterId() { return reporterId; }
    public Long getAssigneeId() { return assigneeId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
