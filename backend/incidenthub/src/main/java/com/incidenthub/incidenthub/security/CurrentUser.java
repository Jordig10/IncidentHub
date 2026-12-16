package com.incidenthub.incidenthub.security;

import com.incidenthub.incidenthub.user.Role;
import org.springframework.security.oauth2.jwt.Jwt;

/** Identidad ya verificada a partir del JWT. Es lo que reciben los servicios para comprobar permisos. */
public record CurrentUser(Long id, Role role) {

    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(Long.valueOf(jwt.getSubject()), Role.valueOf(jwt.getClaimAsString(JwtConfig.ROLE_CLAIM)));
    }

    public boolean is(Role r) {
        return role == r;
    }
}
