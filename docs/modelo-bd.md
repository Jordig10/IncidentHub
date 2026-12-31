# Modelo de las dos bases de datos (R07)

Un contenedor PostgreSQL 18.6 con dos bases separadas. Cada base tiene su propio usuario SQL, y ninguno puede conectarse a la base del otro: `REVOKE CONNECT ... FROM PUBLIC` y `CONNECT` solo a la propia base. Los scripts están en [db/app](../db/app) y [db/log](../db/log). La prueba de permisos es [db/tests/verify-permissions.sh](../db/tests/verify-permissions.sh).

```mermaid
flowchart LR
    API[API Spring Boot]
    subgraph app[incidenthub_app · usuario ih_app]
        users --- incidents
        incidents --- incident_status_history
        incidents --- comments
        incidents --- evidences
    end
    subgraph log[incidenthub_log · usuario ih_log]
        audit_event
    end
    API -- JPA · SELECT/INSERT/UPDATE/DELETE --> app
    API -- JDBC parametrizado · solo INSERT/SELECT --> log
```

## `incidenthub_app`: datos del producto

| Tabla | Contenido | Claves y restricciones |
|---|---|---|
| `users` | Cuentas: `username`, `password_hash` (BCrypt), `full_name`, `role`, `enabled` | `username` único; `role` ∈ EMPLOYEE, ANALYST, ADMIN |
| `incidents` | `title`, `description`, `affected_asset`, `severity`, `status`, fechas | `reporter_id` → `users`; `assignee_id` → `users` (opcional); `status` y `severity` con `CHECK` |
| `incident_status_history` | Cada cambio de estado: `from_status`, `to_status`, `changed_by`, `changed_at` | `incident_id` → `incidents`. `ih_app` solo puede insertar y leer |
| `comments` | Texto (máx. 2000) de un incidente | `incident_id` → `incidents`; `author_id` → `users` |
| `evidences` | Metadatos de ficheros (R04): `public_id` UUID, `stored_name`, `content_type`, `size_bytes`, `sha256` | El fichero se guarda fuera de la base, cifrado y con nombre interno |

Permisos de `ih_app`: solo DML (sin `CREATE`, `DROP` ni `ALTER`). El esquema lo crea el superusuario al iniciar el contenedor.

## `incidenthub_log`: registro interno

| Columna | Contenido |
|---|---|
| `occurred_at` | Fecha y hora |
| `action` | `LOGIN`, `LOGOUT`, `ACCESS_DENIED`, `USER_CREATE`, `USER_ROLE_CHANGE`, `INCIDENT_CREATE`, `INCIDENT_ASSIGN`, `INCIDENT_STATUS_CHANGE`, `EVIDENCE_UPLOAD`, `EVIDENCE_DOWNLOAD` |
| `outcome` | `SUCCESS`, `FAILURE` o `DENIED` |
| `request_id` | Identificador de la petición (cabecera `X-Request-Id`) |
| `actor_id`, `resource_type`, `resource_id` | Quién actúa y sobre qué, si aplica |
| `detail` | Texto corto generado por el servidor (por ejemplo `REPORTED->TRIAGED`) |
| `source_ip` | IP de origen |

Permisos de `ih_log`: solo `INSERT` y `SELECT`, así que nadie puede modificar ni borrar eventos desde la API. Nunca se guardan contraseñas, tokens ni cuerpos de petición. El formato completo está en [formato-logs.md](formato-logs.md).
