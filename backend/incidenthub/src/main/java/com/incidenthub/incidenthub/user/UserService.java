package com.incidenthub.incidenthub.user;

import com.incidenthub.incidenthub.audit.AuditAction;
import com.incidenthub.incidenthub.audit.AuditOutcome;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.common.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Capa de servicio de usuarios: los controladores no acceden al repositorio directamente. */
@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AuditService audit;

    public UserService(UserRepository users, PasswordEncoder passwords, AuditService audit) {
        this.users = users;
        this.passwords = passwords;
        this.audit = audit;
    }

    /** Perfil del usuario autenticado. Si la cuenta ya no existe, el token deja de servir. */
    @Transactional(readOnly = true)
    public UserSummary profile(Long userId) {
        return users.findById(userId)
                .map(UserSummary::from)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Usuario no válido"));
    }

    /** Listado para el administrador. Nunca expone el hash de la contraseña. */
    @Transactional(readOnly = true)
    public List<UserSummary> listAll() {
        return users.findAll().stream().map(UserSummary::from).toList();
    }

    /** Alta de una cuenta por el administrador. La contraseña se guarda solo como hash BCrypt. */
    @Transactional
    public UserSummary create(Long adminId, String username, String fullName, String password, Role role) {
        if (users.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "El nombre de usuario ya existe");
        }
        User user = users.save(new User(username, passwords.encode(password), fullName, role));
        audit.record(AuditAction.USER_CREATE, AuditOutcome.SUCCESS, adminId,
                "USER", user.getId().toString(), "role=" + role);
        return UserSummary.from(user);
    }

    /** Cambio de rol. Se aplica en el siguiente inicio de sesión (el JWT vigente caduca en 15 min). */
    @Transactional
    public UserSummary changeRole(Long adminId, Long userId, Role newRole) {
        if (userId.equals(adminId)) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes cambiar tu propio rol");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        Role old = user.getRole();
        user.changeRole(newRole);
        audit.record(AuditAction.USER_ROLE_CHANGE, AuditOutcome.SUCCESS, adminId,
                "USER", userId.toString(), old + "->" + newRole);
        return UserSummary.from(user);
    }
}
