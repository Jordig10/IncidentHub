package com.incidenthub.incidenthub.incident;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Datos de entrada y salida de la API de incidentes.
 * Las entradas solo tienen los campos que el usuario puede decidir: reportante, estado inicial
 * o fechas nunca se aceptan del cliente (evita asignación masiva).
 */
public final class IncidentDtos {

    private IncidentDtos() {
    }

    public record CreateIncidentRequest(
            @NotBlank @Size(max = 120) String title,
            @NotBlank @Size(max = 4000) String description,
            @NotBlank @Size(max = 120) String affectedAsset,
            @NotNull Severity severity) {
    }

    public record ChangeStatusRequest(@NotNull IncidentStatus status) {
    }

    public record CommentRequest(@NotBlank @Size(max = 2000) String body) {
    }

    public record IncidentSummary(
            Long id, String title, Severity severity, IncidentStatus status,
            String reporterUsername, String assigneeUsername, Instant createdAt, Instant updatedAt) {
    }

    public record IncidentDetail(
            Long id, String title, String description, String affectedAsset, Severity severity,
            IncidentStatus status, String reporterUsername, String assigneeUsername,
            Instant createdAt, Instant updatedAt,
            List<HistoryEntry> history, List<CommentView> comments) {
    }

    public record HistoryEntry(IncidentStatus fromStatus, IncidentStatus toStatus, String changedBy, Instant changedAt) {
    }

    public record CommentView(Long id, String authorUsername, String body, Instant createdAt) {
    }
}
