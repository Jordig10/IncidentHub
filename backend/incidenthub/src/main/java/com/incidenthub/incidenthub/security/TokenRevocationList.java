package com.incidenthub.incidenthub.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Lista de tokens revocados por logout (por su identificador jti) hasta que caducan.
 * Límite aceptado en el MVP: vive en memoria, se pierde al reiniciar y no se comparte entre instancias.
 */
@Component
public class TokenRevocationList {

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();

    public void revoke(String jti, Instant expiresAt) {
        purgeExpired();
        if (jti != null && expiresAt != null) {
            revoked.put(jti, expiresAt);
        }
    }

    public boolean isRevoked(String jti) {
        return jti != null && revoked.containsKey(jti);
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        revoked.values().removeIf(exp -> exp.isBefore(now));
    }
}
