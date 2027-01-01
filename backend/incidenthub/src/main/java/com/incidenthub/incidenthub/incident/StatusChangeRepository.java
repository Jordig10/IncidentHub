package com.incidenthub.incidenthub.incident;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusChangeRepository extends JpaRepository<StatusChange, Long> {

    List<StatusChange> findByIncidentIdOrderByIdAsc(Long incidentId);
}
