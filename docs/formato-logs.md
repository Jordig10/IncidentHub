# Formato del registro interno (base `incidenthub_log`)

Requisito: R07 (base interna separada) · Amenaza relacionada: E5 (Repudiation).

## Campos de cada evento (`audit_event`)

| Campo | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `occurred_at` | timestamptz | sí | Fecha y hora (UTC) en que el servidor registra el evento |
| `action` | texto | sí | Acción, de la lista cerrada de abajo |
| `outcome` | `SUCCESS` / `FAILURE` / `DENIED` | sí | Resultado |
| `request_id` | UUID | sí | Identificador de la petición. Lo genera el servidor y se devuelve en la cabecera `X-Request-Id` |
| `actor_id` | entero | si se conoce | Id del usuario que actúa (id de la tabla `users` de la base de la app) |
| `resource_type` | texto | si aplica | `USER`, `INCIDENT`, `EVIDENCE` |
| `resource_id` | texto | si aplica | Id del recurso afectado |
| `detail` | texto ≤255 | no | Texto corto generado por el servidor (p. ej. `REPORTED->TRIAGED`). Nunca contiene datos del usuario |
| `source_ip` | texto | no | IP de origen de la petición |

## Lo que NUNCA se guarda

Contraseñas (ni en claro ni con hash), tokens JWT, cabeceras `Authorization`, cuerpos de petición, ni nombres o contenido de archivos. Tampoco el nombre de usuario escrito en un login fallido, porque a veces se escribe la contraseña en ese campo por error.

## Acciones registradas

| Acción | Cuándo | Resultado posible | Recurso |
|---|---|---|---|
| `LOGIN` | Inicio de sesión | `SUCCESS` / `FAILURE` | `USER` (si el usuario existe) |
| `LOGOUT` | Cierre de sesión | `SUCCESS` | `USER` |
| `USER_CREATE` | El administrador crea una cuenta | `SUCCESS` | `USER`, `detail` = `role=ROL` |
| `USER_ROLE_CHANGE` | El administrador cambia el rol de una cuenta | `SUCCESS` | `USER`, `detail` = `ROL_ANTERIOR->ROL_NUEVO` |
| `ACCESS_DENIED` | Una petición autenticada pide algo que su rol no permite o sobre un incidente ajeno (403), también al subir o descargar archivos | `DENIED` | ruta en `detail` |
| `INCIDENT_CREATE` | Alta de incidente | `SUCCESS` | `INCIDENT` |
| `INCIDENT_ASSIGN` | Un analista se asigna un incidente | `SUCCESS` | `INCIDENT` |
| `INCIDENT_STATUS_CHANGE` | Cambio de estado | `SUCCESS` / `FAILURE` | `INCIDENT`, `detail` = `ORIGEN->DESTINO` |
| `EVIDENCE_UPLOAD` | Subida de un archivo (R04) o archivo rechazado | `SUCCESS` / `FAILURE` | `EVIDENCE` si se guarda; `INCIDENT` si se rechaza, con el motivo en `detail`: `missing_or_empty`, `too_large`, `type_not_allowed` o `malformed` |
| `EVIDENCE_DOWNLOAD` | Descarga de un archivo (R04) | `SUCCESS` / `FAILURE` | `EVIDENCE`; si falla, `detail` = `not_found` o `storage_error` (el archivo no se puede leer o descifrar) |

Mínimo exigido por el enunciado: un `LOGIN` con `FAILURE` y un `INCIDENT_STATUS_CHANGE`.

## Ejemplo

```
occurred_at          | action                 | outcome | request_id                           | actor_id | resource_type | resource_id | detail
2026-12-16 18:30:02Z | LOGIN                  | FAILURE | 3f6c...e1                            |        1 | USER          | 1           | bad_credentials
2026-12-16 18:31:10Z | INCIDENT_STATUS_CHANGE | SUCCESS | 9a02...7c                            |        3 | INCIDENT      | 1           | REPORTED->TRIAGED
```

## Protección del registro

- El usuario SQL `ih_log` solo tiene `INSERT` y `SELECT`: no puede modificar ni borrar eventos. Lo comprueba `db/tests/verify-permissions.sh`.
- El usuario de la app (`ih_app`) no tiene `CONNECT` sobre esta base.
- La API no ofrece ningún endpoint para editar o borrar eventos. Solo el administrador puede leerlos.
