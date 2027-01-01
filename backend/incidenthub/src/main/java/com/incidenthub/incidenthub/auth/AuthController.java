package com.incidenthub.incidenthub.auth;

import com.incidenthub.incidenthub.security.CurrentUser;
import com.incidenthub.incidenthub.user.UserService;
import com.incidenthub.incidenthub.user.UserSummary;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** R01: iniciar sesión, cerrar sesión y consultar el propio perfil. Contrato en docs/contrato-api.md. */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService auth;
    private final UserService users;

    public AuthController(AuthService auth, UserService users) {
        this.auth = auth;
        this.users = users;
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
        auth.logout(jwt);
        return ResponseEntity.noContent().build();
    }

    /** Perfil del usuario autenticado, leído de la base de la aplicación. */
    @GetMapping("/me")
    public UserSummary me(@AuthenticationPrincipal Jwt jwt) {
        return users.profile(CurrentUser.from(jwt).id());
    }
}
