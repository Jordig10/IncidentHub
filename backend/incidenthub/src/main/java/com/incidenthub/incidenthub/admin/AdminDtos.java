package com.incidenthub.incidenthub.admin;

import com.incidenthub.incidenthub.user.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos de entrada de la gestión de cuentas del administrador. */
public final class AdminDtos {

    private AdminDtos() {
    }

    public record CreateUserRequest(
            @NotBlank @Pattern(regexp = "[a-z0-9._-]{3,50}") String username,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotNull Role role) {

        /** Evita que la contraseña aparezca si el objeto se imprime en un log. */
        @Override
        public String toString() {
            return "CreateUserRequest[username=" + username + ", role=" + role + ", password=***]";
        }
    }

    public record ChangeRoleRequest(@NotNull Role role) {
    }
}
