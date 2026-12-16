-- Base de la aplicación: incidenthub_app
-- Cuentas, roles, incidentes, estados, comentarios y metadatos de evidencias.
-- El esquema lo crea el superusuario; ih_app solo tiene DML (sin DDL).

REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO ih_app;

CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,           -- BCrypt, nunca la contraseña
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('EMPLOYEE', 'ANALYST', 'ADMIN')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE incidents (
    id             BIGSERIAL    PRIMARY KEY,
    title          VARCHAR(120) NOT NULL,
    description    VARCHAR(4000) NOT NULL,
    affected_asset VARCHAR(120) NOT NULL,
    severity       VARCHAR(10)  NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status         VARCHAR(20)  NOT NULL DEFAULT 'REPORTED'
                   CHECK (status IN ('REPORTED', 'TRIAGED', 'IN_INVESTIGATION', 'CONTAINED', 'CLOSED')),
    reporter_id    BIGINT       NOT NULL REFERENCES users(id),
    assignee_id    BIGINT       REFERENCES users(id),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_incidents_reporter ON incidents(reporter_id);
CREATE INDEX idx_incidents_status   ON incidents(status);

-- Historial funcional visible en la app (la traza de seguridad va a incidenthub_audit).
CREATE TABLE incident_status_history (
    id          BIGSERIAL   PRIMARY KEY,
    incident_id BIGINT      NOT NULL REFERENCES incidents(id),
    from_status VARCHAR(20),
    to_status   VARCHAR(20) NOT NULL,
    changed_by  BIGINT      NOT NULL REFERENCES users(id),
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE comments (
    id          BIGSERIAL     PRIMARY KEY,
    incident_id BIGINT        NOT NULL REFERENCES incidents(id),
    author_id   BIGINT        NOT NULL REFERENCES users(id),
    body        VARCHAR(2000) NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- R04: solo metadatos; el fichero vive en el volumen del servidor con nombre UUID.
CREATE TABLE evidences (
    id            BIGSERIAL    PRIMARY KEY,
    public_id     UUID         NOT NULL UNIQUE,     -- identificador no predecible (E6)
    incident_id   BIGINT       NOT NULL REFERENCES incidents(id),
    uploaded_by   BIGINT       NOT NULL REFERENCES users(id),
    original_name VARCHAR(255) NOT NULL,
    stored_name   VARCHAR(64)  NOT NULL UNIQUE,
    content_type  VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL CHECK (size_bytes > 0),
    sha256        CHAR(64)     NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Mínimo privilegio: solo lectura/escritura de filas.
-- Sin DELETE sobre el historial (solo inserción).
GRANT SELECT, INSERT, UPDATE, DELETE ON users, incidents, comments, evidences TO ih_app;
GRANT SELECT, INSERT ON incident_status_history TO ih_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO ih_app;
