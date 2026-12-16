# Contrato de la API REST (R06)

URL base: `http://localhost:8080/api`. Formato JSON. Autenticación: cabecera `Authorization: Bearer <accessToken>`.
Todas las respuestas llevan la cabecera `X-Request-Id`, el mismo identificador que se guarda en la base interna.

## Formato de error (común)

```json
{ "timestamp": "...", "status": 401, "error": "Unauthorized",
  "message": "texto seguro para el usuario", "requestId": "uuid", "fieldErrors": { "campo": "motivo" } }
```

Nunca incluye trazas, SQL ni detalles internos. `fieldErrors` solo aparece en los errores 400 de validación.

| Código | Cuándo |
|---|---|
| 400 | Datos no válidos o JSON mal formado |
| 401 | Sin token, token manipulado, caducado o cerrado con logout, o credenciales incorrectas |
| 403 | Autenticado pero sin permiso (queda registrado `ACCESS_DENIED`) |
| 404 | No existe, o no es tuyo (para no revelar que existe) |
| 409 | Transición de estado no permitida |
| 500 | Error interno (el detalle solo va al log del servidor) |

## Autenticación (R01)

### `POST /api/auth/login` (público)
Entrada: `{ "username": "1-50 car.", "password": "1-128 car." }`

- **200**: `{ "accessToken", "tokenType": "Bearer", "expiresIn": 900, "user": { "id", "username", "fullName", "role", "enabled" } }`
- **400**: algún campo vacío o demasiado largo.
- **401**: `"Usuario o contraseña incorrectos"`. Mismo mensaje si el usuario no existe. Se registra `LOGIN/FAILURE`.

### `POST /api/auth/logout` (autenticado)
- **204**: el token queda revocado hasta que caduca. Se registra `LOGOUT`.

### `GET /api/me` (autenticado)
- **200**: perfil del usuario del token, leído de la base de la aplicación. Nunca incluye el hash de la contraseña.

## Administración (solo ADMIN)

### `GET /api/admin/users`
- **200**: `[{ "id", "username", "fullName", "role", "enabled" }]`
- **403**: para EMPLOYEE o ANALYST.

### `GET /api/admin/audit`
- **200**: los últimos 100 eventos: `[{ "id", "occurredAt", "action", "outcome", "requestId", "actorId", "resourceType", "resourceId", "detail" }]`
- **403**: para EMPLOYEE o ANALYST.

## Incidentes (R02, R03): pendiente, issue 4

Ver la especificación en [planificacion.md](planificacion.md#especificacion-de-la-issue-4-incidentes).
