# Planificación del MVP (AA1.2)

## Alcance: requisitos que cubre el MVP

Se mantienen los identificadores de la AA1.1. Cambio respecto a la AA1.1: **R07 se divide** en la base de la aplicación y la base interna de registro. El antiguo R08 (auditoría) pasa a formar parte de R07.

| Req. | Qué entra en el MVP | Estado |
|---|---|---|
| R01 | Login/logout local con usuario y contraseña, 3 perfiles y una acción propia de cada uno | Hecho (backend + login) |
| R02 | Incidente vinculado al reportante y al analista; estados REPORTED → TRIAGED → IN_INVESTIGATION → CONTAINED → CLOSED (con reapertura), validados en el servidor | Hecho por Sergi en `feature/incidentes` (pendiente de merge) |
| R03 | Listado de incidentes según el perfil y comentarios de texto | Hecho por Sergi en `feature/incidentes` (pendiente de merge) |
| R04 | Subir y descargar una evidencia por la API, con validación de tipo y tamaño y nombre interno UUID | 19–23 dic |
| R05 | SPA React que consume solo la API | Login y perfil (Jordi) y vistas de incidentes (Sergi) hechos |
| R06 | API REST Spring Boot con contrato documentado ([api.md](api.md)) | En curso |
| R07 | Dos bases PostgreSQL separadas, con usuarios SQL distintos y mínimo privilegio | Hecho |

Fuera del MVP: proveedor de login externo, MFA, notificaciones, métricas, antivirus y refresh token.

## Recorridos completos (uno por perfil)

1. **Empleado**: entra → reporta un incidente → lo ve en su lista y no puede ver los de otros.
2. **Analista**: entra → ve los incidentes nuevos → se asigna uno → cambia el estado (queda registrado en la base interna).
3. **Administrador**: entra → ve los usuarios → consulta el registro interno (logins fallidos, cambios de estado, accesos denegados).

## Issues, ramas y criterios de aceptación

Cada issue se crea en GitHub (pestaña *Issues*) con este texto. Cada rama sale de `develop` y vuelve a `develop` con una PR que incluye `Closes #N`.

| # | Issue / rama | Responsable | Criterio de aceptación |
|---|---|---|---|
| #4 | Dos bases de datos y formato de logs · `feature/bases-datos` | Jordi | `docker compose up -d` crea `incidenthub_app` e `incidenthub_audit`; `db/tests/verify-permissions.sh` da 0 fallos; existe `docs/formato-logs.md` |
| #5 | Autenticación y perfiles (R01) · `feature/auth-perfiles` | Jordi | Login correcto da 200 + token; login incorrecto da 401 y queda un `LOGIN/FAILURE` en la base interna; `/api/admin/**` da 403 a quien no es admin (TDD ciclo 1); logout invalida el token |
| #6 | Pantalla de login y perfil (R05) · `feature/frontend-login` | Jordi | React muestra el perfil leído de `GET /api/me`; el admin ve usuarios y registro; React no accede a ninguna base |
| #1 | Incidentes y estados (R02, R03) · `feature/incidentes` | Sergi | Ver la [especificación](#especificacion-de-la-issue-1-incidentes) |
| #2 | Vistas de incidentes por perfil (R05) · `feature/incidentes-frontend` | Sergi | El empleado crea y lista los suyos; el analista lista todos y cambia el estado; los errores de la API se muestran sin interpretar HTML |
| #3 | DFD actualizado y trazabilidad · `feature/docs-dfd` | Sergi | El DFD1 incluye D4 «Registro interno» en una base separada y los flujos hacia ella; `docs/trazabilidad.md` está completo con pruebas y evidencias |
| #7 | Planificación, README y contrato API · `feature/docs-planificacion` | Jordi | README con los comandos verificados y las cuentas; este documento |

### Especificación de la issue #1 (incidentes)

Endpoints (todos con token y comprobación en el servidor):

| Método y ruta | Quién | Reglas |
|---|---|---|
| `POST /api/incidents` | EMPLOYEE (y ANALYST) | Valida `title` (1–120), `description` (1–4000), `affectedAsset` (1–120) y `severity` (enum). `reporter` = usuario del token, nunca del cuerpo. Estado inicial `REPORTED`. Se registra `INCIDENT_CREATE` |
| `GET /api/incidents` | todos | El EMPLOYEE solo recibe los suyos; ANALYST y ADMIN reciben todos. Filtro opcional `?status=` |
| `GET /api/incidents/{id}` | todos | Un EMPLOYEE que pide un incidente ajeno recibe **404** (E2, IDOR) |
| `PATCH /api/incidents/{id}/status` | ANALYST | Solo transiciones válidas (si no, 409). Guarda `incident_status_history` y registra `INCIDENT_STATUS_CHANGE` con `detail` = `ORIGEN->DESTINO` |
| `POST /api/incidents/{id}/comments` | propietario o ANALYST | Texto 1–2000. React lo muestra como texto, nunca como HTML (E3) |

Tests que hay que escribir **antes** del código (en `backend/.../incident/`, heredando de `IntegrationTest`):
- `empleado2` no puede leer el incidente 1 de `empleado1` (404).
- `empleado1` no puede cambiar estados (403).
- `REPORTED -> CLOSED` da 409 y `REPORTED -> TRIAGED` da 200.
- Tras un cambio de estado existe en la base interna una fila `INCIDENT_STATUS_CHANGE` con el `X-Request-Id` de la respuesta.

Piezas ya disponibles: tablas en `db/app/01-schema.sql`, `AuditService.record(...)`, `CurrentUser.from(jwt)`, `ApiException`, y `login()`/`getAs()` en los tests.

## Hitos

| Fecha | Qué pide el enunciado | Estado | Evidencia |
|---|---|---|---|
| 11 dic | Dos bases configuradas, formato de logs, React lee un dato de la base vía API | Hecho el 16 dic (con retraso) | [r07-permisos-bd.txt](evidencias/r07-permisos-bd.txt), [hito-11dic-e2e.txt](evidencias/hito-11dic-e2e.txt), [formato-logs.md](formato-logs.md) |
| 18 dic | Recorridos con los 3 perfiles, permisos en el servidor, primer ciclo TDD | En curso: hechos los permisos y TDD 1; incidentes hechos por Sergi (issues #1 y #2), pendientes de merge | [tdd/](evidencias/tdd/) |
| 19–23 dic | Evidencias adjuntas (R04), operación registrada, elegir el control criptográfico | Pendiente | |
| 24–30 dic | Criptografía, TDD ciclo 2, pruebas y documentación | Pendiente | |
| 30 dic | Rama release, build en `build/`, tag `v1.0.0-aa1.2`, verificado desde un clon limpio en Linux | Pendiente | |

## Desviaciones y riesgos

| Tipo | Descripción | Tratamiento |
|---|---|---|
| Desviación | El hito del 11 dic se completó el 16 dic | Recuperado antes del hito del 18 |
| Desviación | Para firmar los JWT se usa Nimbus (incluido en Spring Security) en lugar de jjwt (AA1.1) | Ver [docs/ia/uso-ia.md](ia/uso-ia.md); pendiente de decisión en `decisions.md` |
| Desviación | No hay refresh token: solo access token de 15 min | Riesgo aceptado: hay que volver a entrar al caducar |
| Riesgo aceptado | La lista de tokens revocados vive en memoria: se pierde al reiniciar | Aceptable en local con una sola instancia; el token caduca en 15 min igualmente |
| Riesgo aceptado | Si la base interna falla, la petición continúa (solo queda en el log del servidor) | Prioriza la disponibilidad; revisar en la AA1.3 |
| Riesgo pendiente | Sin HTTPS en local | El despliegue con proxy HTTPS queda para la AA1.3 |
| Riesgo pendiente | Sin límite de peticiones en el login (fuerza bruta) | Pendiente de decidir |
