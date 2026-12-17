package com.incidenthub.incidenthub.user;

import com.incidenthub.incidenthub.common.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Capa de servicio de usuarios: los controladores no acceden al repositorio directamente. */
@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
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
}
