# Contrato de la API REST (R06)

URL base: `http://localhost:8080/api`. En desarrollo, React la llama a través del proxy de Vite (`http://127.0.0.1:5173/api`).
Formato JSON. Autenticación: cabecera `Authorization: Bearer <accessToken>`, un JWT HS256 que caduca a los 15 minutos.
Todas las respuestas llevan la cabecera `X-Request-Id`, el mismo identificador que se guarda en la base interna (`incidenthub_log`).

## Errores

```json
{ "timestamp": "...", "status": 403, "error": "Forbidden",
  "message": "texto seguro para el usuario", "requestId": "uuid", "fieldErrors": { "campo": "motivo" } }
```

Nunca incluye trazas, SQL, contraseñas ni tokens. `fieldErrors` solo aparece en los errores 400 de validación.

| Código | Cuándo |
|---|---|
| 400 | Datos no válidos, valor de enumerado desconocido o JSON mal formado |
| 401 | Sin token, token manipulado, caducado o cerrado con logout, o credenciales incorrectas |
| 403 | Autenticado pero sin permiso por rol o sobre el recurso. Queda registrado `ACCESS_DENIED` |
| 404 | El recurso no existe |
| 409 | Transición de estado no permitida, usuario repetido o cambio del propio rol |
| 413 | El archivo supera los 5 MB |
| 415 | El archivo no es PNG, JPEG ni PDF |
| 500 | Error interno. El detalle solo va al log del servidor, enlazado por `requestId` |

## Permisos por operación

| Operación | EMPLOYEE | ANALYST | ADMIN | Anónimo |
|---|---|---|---|---|
| `POST /auth/login` | sí | sí | sí | sí |
| `POST /auth/logout`, `GET /me` | sí | sí | sí | 401 |
| `POST /incidents` | sí | sí | 403 | 401 |
| `GET /incidents` | solo los suyos | todos | todos | 401 |
| `GET /incidents/{id}` | solo si es suyo (si no, 403) | sí | sí | 401 |
| `POST /incidents/{id}/assign` | 403 | sí | 403 | 401 |
| `PATCH /incidents/{id}/status` | 403 | solo si lo tiene asignado (si no, 403) | 403 | 401 |
| `POST /incidents/{id}/comments` | solo si es suyo (si no, 403) | sí | 403 | 401 |
| `POST /incidents/{id}/evidences`, `GET /incidents/{id}/evidences/{evidenceId}` | solo si el incidente es suyo (si no, 403) | sí | 403 | 401 |
| `GET /admin/users`, `GET /admin/audit` | 403 | 403 | sí | 401 |
| `POST /admin/users`, `PATCH /admin/users/{id}/role` | 403 | 403 | sí | 401 |

El rol se comprueba en la configuración de seguridad y con `@PreAuthorize`. El permiso sobre cada incidente se comprueba en `IncidentPolicy`. React solo oculta botones; quien decide es la API.

## Autenticación (R01)

### `POST /api/auth/login`
Entrada: `{ "username": "1-50 car.", "password": "1-128 car." }`
- **200**: `{ "accessToken", "tokenType": "Bearer", "expiresIn": 900, "user": { "id", "username", "fullName", "role", "enabled" } }`
- **400**: campo vacío o demasiado largo.
- **401**: `"Usuario o contraseña incorrectos"`, también si el usuario no existe. Se registra `LOGIN` / `FAILURE`.

### `POST /api/auth/logout`
- **204**: el token queda revocado hasta que caduca. Se registra `LOGOUT`.

### `GET /api/me`
- **200**: perfil del usuario del token, leído de `incidenthub_app`. Nunca incluye el hash de la contraseña.

## Incidentes (R02, R03)

### `POST /api/incidents`
Entrada: `{ "title": "1-120", "description": "1-4000", "affectedAsset": "1-120", "severity": "LOW|MEDIUM|HIGH|CRITICAL" }`
El reportante es siempre el usuario del token y el estado inicial es `REPORTED`; el cliente no puede fijarlos.
- **201** + `Location: /api/incidents/{id}`: detalle del incidente. Se registra `INCIDENT_CREATE`.
- **400**: errores por campo.

### `GET /api/incidents?status=`
- **200**: `[{ "id", "title", "severity", "status", "reporterUsername", "assigneeUsername", "createdAt", "updatedAt" }]`, ordenados del más nuevo al más antiguo. Un EMPLOYEE solo recibe los suyos.
- **400**: `status` desconocido.

### `GET /api/incidents/{id}`
- **200**: el incidente con `description`, `affectedAsset`, `history` (cambios de estado), `comments` y `evidences` (sus archivos, con los mismos campos que devuelve la subida).
- **403**: un empleado pide un incidente de otro. **404**: no existe.

### `POST /api/incidents/{id}/assign`
- **200**: el incidente queda asignado al analista del token. Se registra `INCIDENT_ASSIGN`.

### `PATCH /api/incidents/{id}/status`
Entrada: `{ "status": "TRIAGED" }`. Transiciones permitidas:

```
REPORTED → TRIAGED → IN_INVESTIGATION → CONTAINED → CLOSED
CLOSED → IN_INVESTIGATION   (reapertura)
```

- **200**: guarda el cambio en el historial y registra `INCIDENT_STATUS_CHANGE` / `SUCCESS` con `detail` = `ORIGEN->DESTINO`.
- **403**: no es analista, o el incidente no está asignado a ese analista.
- **409**: `"Transición de estado no permitida: REPORTED->CLOSED"`. Se registra `INCIDENT_STATUS_CHANGE` / `FAILURE`.

### `POST /api/incidents/{id}/comments`
Entrada: `{ "body": "1-2000" }`. El texto se guarda tal cual y React lo muestra como texto, nunca como HTML.
- **201**: `{ "id", "authorUsername", "body", "createdAt" }`. **403**: un empleado comenta en un incidente de otro.

## Archivos de un incidente (R04)

### `POST /api/incidents/{id}/evidences`
Entrada: formulario `multipart/form-data` con el archivo en el campo `file`. Se aceptan PNG, JPEG y PDF de hasta 5 MB. El tipo se decide por los primeros bytes del contenido, no por el nombre ni por el tipo que declara el cliente.
- **201** + `Location: /api/incidents/{id}/evidences/{evidenceId}`: `{ "id": "uuid", "fileName", "contentType", "sizeBytes", "uploaderUsername", "uploadedAt" }`. Se registra `EVIDENCE_UPLOAD` / `SUCCESS`.
- **400**: falta el archivo o está vacío. **413**: pesa más de 5 MB. **415**: tipo no permitido. Los tres se registran como `EVIDENCE_UPLOAD` / `FAILURE`.
- **403**: el incidente es de otro empleado, o lo pide un administrador. El permiso se comprueba antes de leer el archivo. **404**: el incidente no existe.

El nombre interno y la ruta en el servidor no aparecen en ninguna respuesta.

### `GET /api/incidents/{id}/evidences/{evidenceId}`
- **200**: el contenido del archivo, con `Content-Disposition: attachment` para que el navegador lo descargue y no lo abra. Si la extensión del nombre no coincide con el tipo real, se añade la correcta (`foto.exe` se descarga como `foto.exe.png`). Se registra `EVIDENCE_DOWNLOAD` / `SUCCESS`.
- **403**: igual que en la subida. **404**: el archivo no existe o es de otro incidente. **500**: el archivo guardado se ha modificado o no se puede descifrar. En estos dos últimos casos se registra `EVIDENCE_DOWNLOAD` / `FAILURE`.

## Administración (solo ADMIN)

### `GET /api/admin/users`
- **200**: `[{ "id", "username", "fullName", "role", "enabled" }]`.

### `POST /api/admin/users`
Entrada: `{ "username": "[a-z0-9._-]{3,50}", "fullName": "1-100", "password": "12-72", "role": "EMPLOYEE|ANALYST|ADMIN" }`
- **201** + `Location: /api/admin/users/{id}`: la cuenta creada, sin contraseña. La contraseña se guarda como hash BCrypt. Se registra `USER_CREATE` con `detail` = `role=ROL`.
- **400**: datos no válidos; la respuesta nunca repite la contraseña. **409**: el nombre de usuario ya existe.

### `PATCH /api/admin/users/{id}/role`
Entrada: `{ "role": "ANALYST" }`
- **200**: la cuenta con el rol nuevo. Se registra `USER_ROLE_CHANGE` con `detail` = `ANTERIOR->NUEVO`. El rol nuevo se aplica en el siguiente inicio de sesión de esa cuenta.
- **404**: la cuenta no existe. **409**: el administrador intenta cambiar su propio rol.

### `GET /api/admin/audit`
- **200**: los últimos 100 eventos de `incidenthub_log`: `[{ "id", "occurredAt", "action", "outcome", "requestId", "actorId", "resourceType", "resourceId", "detail" }]`.
