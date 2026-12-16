package com.incidenthub.incidenthub.common;

import org.springframework.http.HttpStatus;

/** Error de negocio con estado HTTP y mensaje seguro para mostrar al cliente. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
