-- Base interna del servidor: incidenthub_audit
-- Registro de trazabilidad. Formato documentado en docs/formato-logs.md.
-- Prohibido guardar contraseñas, tokens o cuerpos de petición.

REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO ih_audit;

CREATE TABLE audit_event (
    id            BIGSERIAL    PRIMARY KEY,
    occurred_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),   -- fecha y hora
    action        VARCHAR(40)  NOT NULL,                 -- p.ej. LOGIN, INCIDENT_STATUS_CHANGE
    outcome       VARCHAR(10)  NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED')),
    request_id    UUID         NOT NULL,                 -- identificador de la petición
    actor_id      BIGINT,                                -- usuario que actúa (si se conoce)
    resource_type VARCHAR(30),                           -- p.ej. INCIDENT, USER, EVIDENCE
    resource_id   VARCHAR(64),
    detail        VARCHAR(255),                          -- texto corto controlado por el servidor
    source_ip     VARCHAR(45)
);
CREATE INDEX idx_audit_occurred ON audit_event(occurred_at);
CREATE INDEX idx_audit_actor    ON audit_event(actor_id);

-- Solo inserción y lectura: el registro no se puede modificar ni borrar desde la API (E5).
GRANT SELECT, INSERT ON audit_event TO ih_audit;
GRANT USAGE ON SEQUENCE audit_event_id_seq TO ih_audit;
