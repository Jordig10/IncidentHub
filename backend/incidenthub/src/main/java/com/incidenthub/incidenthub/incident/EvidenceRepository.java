package com.incidenthub.incidenthub.incident;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {

    List<Evidence> findByIncidentIdOrderByIdAsc(Long incidentId);

    /** Busca por los dos ids: así un archivo no se puede pedir desde otro incidente. */
    Optional<Evidence> findByPublicIdAndIncidentId(UUID publicId, Long incidentId);
}
