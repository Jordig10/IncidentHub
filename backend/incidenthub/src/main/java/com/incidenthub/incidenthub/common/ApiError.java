package com.incidenthub.incidenthub.common;

import java.time.Instant;
import java.util.Map;

/** Formato único de error de la API. Nunca incluye trazas ni detalles internos. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String requestId,
        Map<String, String> fieldErrors) {

    public static ApiError of(int status, String error, String message, String requestId) {
        return new ApiError(Instant.now(), status, error, message, requestId, null);
    }
}
