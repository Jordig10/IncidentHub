package com.incidenthub.incidenthub.admin;

import com.incidenthub.incidenthub.audit.AuditEventView;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.user.UserRepository;
import com.incidenthub.incidenthub.user.UserSummary;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Acciones propias del perfil Administrador (R01): ver cuentas y consultar el registro interno.
 * Doble control: regla de URL en SecurityConfig y @PreAuthorize aquí, por si el controlador cambia de ruta.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private static final int AUDIT_PAGE_SIZE = 100;

    private final UserRepository users;
    private final AuditService audit;

    public AdminController(UserRepository users, AuditService audit) {
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/users")
    public List<UserSummary> users() {
        return users.findAll().stream().map(UserSummary::from).toList();
    }

    @GetMapping("/audit")
    public List<AuditEventView> audit() {
        return audit.latest(AUDIT_PAGE_SIZE);
    }
}
