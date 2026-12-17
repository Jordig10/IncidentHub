package com.incidenthub.incidenthub.admin;

import com.incidenthub.incidenthub.admin.AdminDtos.ChangeRoleRequest;
import com.incidenthub.incidenthub.admin.AdminDtos.CreateUserRequest;
import com.incidenthub.incidenthub.audit.AuditEventView;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.security.CurrentUser;
import com.incidenthub.incidenthub.user.UserService;
import com.incidenthub.incidenthub.user.UserSummary;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * Acciones propias del perfil Administrador (R01): gestionar cuentas y consultar el registro interno.
 * Doble control: regla de URL en SecurityConfig y @PreAuthorize aquí, por si el controlador cambia de ruta.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private static final int AUDIT_PAGE_SIZE = 100;

    private final UserService users;
    private final AuditService audit;

    public AdminController(UserService users, AuditService audit) {
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/users")
    public List<UserSummary> users() {
        return users.listAll();
    }

    @PostMapping("/users")
    public ResponseEntity<UserSummary> createUser(@AuthenticationPrincipal Jwt jwt,
                                                  @Valid @RequestBody CreateUserRequest req) {
        UserSummary created = users.create(CurrentUser.from(jwt).id(),
                req.username(), req.fullName(), req.password(), req.role());
        return ResponseEntity.created(URI.create("/api/admin/users/" + created.id())).body(created);
    }

    @PatchMapping("/users/{id}/role")
    public UserSummary changeRole(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                  @Valid @RequestBody ChangeRoleRequest req) {
        return users.changeRole(CurrentUser.from(jwt).id(), id, req.role());
    }

    @GetMapping("/audit")
    public List<AuditEventView> audit() {
        return audit.latest(AUDIT_PAGE_SIZE);
    }
}
