package com.incidenthub.incidenthub.auth;

import com.incidenthub.incidenthub.audit.AuditAction;
import com.incidenthub.incidenthub.audit.AuditOutcome;
import com.incidenthub.incidenthub.audit.AuditService;
import com.incidenthub.incidenthub.common.ApiException;
import com.incidenthub.incidenthub.security.JwtService;
import com.incidenthub.incidenthub.security.TokenRevocationList;
import com.incidenthub.incidenthub.user.User;
import com.incidenthub.incidenthub.user.UserRepository;
import com.incidenthub.incidenthub.user.UserSummary;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    /** Mensaje único: no revela si el usuario existe o si falló la contraseña. */
    static final String BAD_CREDENTIALS = "Usuario o contraseña incorrectos";

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtService jwt;
    private final TokenRevocationList revocations;
    private final AuditService audit;
    /** Hash ficticio para gastar el mismo tiempo cuando el usuario no existe (evita enumeración por tiempo). */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtService jwt,
                       TokenRevocationList revocations, AuditService audit) {
        this.users = users;
        this.passwords = passwords;
        this.jwt = jwt;
        this.revocations = revocations;
        this.audit = audit;
        this.dummyHash = passwords.encode("dummy-password-for-timing");
    }

    public LoginResponse login(LoginRequest req) {
        Optional<User> found = users.findByUsername(req.username());
        String hash = found.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordOk = passwords.matches(req.password(), hash);

        if (found.isEmpty() || !passwordOk || !found.get().isEnabled()) {
            Long actorId = found.map(User::getId).orElse(null);
            audit.record(AuditAction.LOGIN, AuditOutcome.FAILURE, actorId, "USER",
                    actorId == null ? null : actorId.toString(),
                    found.isEmpty() ? "unknown_user" : (!passwordOk ? "bad_credentials" : "account_disabled"));
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS);
        }

        User user = found.get();
        JwtService.IssuedToken token = jwt.issue(user);
        audit.record(AuditAction.LOGIN, AuditOutcome.SUCCESS, user.getId(), "USER", user.getId().toString(), null);
        return new LoginResponse(token.value(), "Bearer", token.expiresInSeconds(), UserSummary.from(user));
    }

    public void logout(Jwt token) {
        revocations.revoke(token.getId(), token.getExpiresAt());
        audit.record(AuditAction.LOGOUT, AuditOutcome.SUCCESS, Long.valueOf(token.getSubject()), "USER",
                token.getSubject(), null);
    }
}
