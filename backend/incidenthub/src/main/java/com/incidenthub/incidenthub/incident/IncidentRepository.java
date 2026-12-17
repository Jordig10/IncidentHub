package com.incidenthub.incidenthub.incident;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Consultas parametrizadas generadas por Spring Data.
 * El orden es fijo (id descendente): el cliente no elige el campo de ordenación (CVE-2026-47834).
 */
public interface IncidentRepository extends JpaRepository<Incident, Long> {

    List<Incident> findAllByOrderByIdDesc();

    List<Incident> findByStatusOrderByIdDesc(IncidentStatus status);

    List<Incident> findByReporterIdOrderByIdDesc(Long reporterId);

    List<Incident> findByReporterIdAndStatusOrderByIdDesc(Long reporterId, IncidentStatus status);

    Optional<Incident> findByIdAndReporterId(Long id, Long reporterId);
}
