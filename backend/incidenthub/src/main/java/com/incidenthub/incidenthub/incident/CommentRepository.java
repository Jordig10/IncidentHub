package com.incidenthub.incidenthub.incident;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByIncidentIdOrderByIdAsc(Long incidentId);
}
