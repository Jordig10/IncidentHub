package com.incidenthub.incidenthub.user;

/** Vista pública de un usuario: nunca incluye el hash de la contraseña. */
public record UserSummary(Long id, String username, String fullName, Role role, boolean enabled) {

    public static UserSummary from(User u) {
        return new UserSummary(u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.isEnabled());
    }
}
