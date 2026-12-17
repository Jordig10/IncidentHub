# Prompt del hito del 11 de diciembre

Este prompt lo redactó el equipo con la estructura que recomendó el profesor (CONTEXTO, REQUERIMIENTOS, LIMITACIONES, ENTREGABLES). Se escribió el 17 de diciembre, **después** de hacer el trabajo con un prompt informal, para comparar lo que se pidió con lo que se obtuvo. A partir de ahora, cada hito empieza con un prompt de este tipo.

## Prompt (texto original del equipo)

```text
CONTEXTO
Somos el Grup 2 (Jordi Gómez y Sergi Pons) y desarrollamos IncidentHub para la actividad AA1.2 "Desenvolupament segur". Es un gestor de incidencias de seguridad para pymes, con tres perfiles: Empleado (reporta y ve sus incidentes), Analista (gestiona incidentes) y Administrador (usuarios y roles). Partimos del diseño del AA1.1 (requisitos R01-R07, DFD y STRIDE), que tienes en docs/referencia/informe_AA1.1.pdf, y del enunciado en docs/referencia/AA1.2_Desenvolupament_Segur.pdf. Léelos antes de empezar.
Stack fijado en el AA1.1: Java 25, Spring Boot 4.1.x con Maven Wrapper, React 19 con Vite, PostgreSQL 18. Todo debe ejecutarse en local y en Linux, sin servicios externos.
En este hito queremos la base del proyecto: estructura, dos bases de datos separadas y un primer circuito React → API → SQL.

REQUERIMIENTOS
Por orden:
1. Revisa lo que ya existe en el repositorio y propón la estructura final antes de tocar nada: backend/, frontend/, db/app/, db/log/, docs/ y README.md.
2. Bases de datos (R07). Crea dos bases PostgreSQL separadas, no dos tablas:
   - incidenthub_app: cuentas, roles, incidentes, estados, comentarios y metadatos de ficheros.
   - incidenthub_log: solo eventos de trazabilidad.
   Para cada base, prepara un script de esquema y otro de datos ficticios (tres cuentas de ejemplo, una por perfil, y algunos incidentes).
3. Roles SQL con mínimo privilegio. Crea una cuenta para la base de la app y otra para la base de logs (solo inserción y lectura). Quita el permiso CONNECT por defecto (PUBLIC) para que la cuenta de la app no pueda conectarse a incidenthub_log. Incluye un script o comando que demuestre que ese acceso falla.
4. Formato de log. Define la tabla de eventos de incidenthub_log con: fecha y hora, acción, resultado, identificador de petición y, si procede, id del actor y id del recurso. No se guardan nunca contraseñas, tokens ni cuerpos de petición. Documenta el formato y los valores posibles de acción y resultado en docs/formato-logs.md.
5. Backend. Genera el esqueleto de Spring Boot con Spring Web, Spring Security, Spring Data JPA, Validation y PostgreSQL Driver. Configura dos fuentes de datos: JPA para la base de la app y JDBC con consultas parametrizadas para la base de logs. Separa controlador, servicio, repositorio, modelo y DTOs. Añade un filtro que asigne un identificador a cada petición.
6. Primer endpoint. GET /api/incidents devuelve la lista de incidentes de ejemplo (sin autenticación de momento; configura Spring Security de forma explícita y temporal para solo ese endpoint y déjalo marcado con un TODO).
7. Frontend. Crea el proyecto React con Vite en frontend/, con proxy de desarrollo al backend (puerto 8080), y una pantalla que muestre la lista de incidentes leída desde la API. React nunca accede a las bases ni a los ficheros.
8. README.md con los comandos verificados en Linux para: crear las dos bases y sus roles, cargar los datos ficticios, arrancar el backend y el frontend.

LIMITACIONES
- Respeta la arquitectura existente y los identificadores R01-R07 del AA1.1.
- No incluyas dependencias innecesarias ni versiones sin fijar.
- No subas secretos: credenciales en un fichero local ignorado por Git y un fichero de ejemplo con valores falsos.
- Todas las consultas SQL deben ser parametrizadas.
- Comenta el código y mantén una estructura de componentes clara.
- Trabaja en una rama feature/* creada desde develop. No hagas push ni merge; propónme los mensajes de commit y yo los hago.
- Si algo del enunciado es ambiguo o tienes que tomar una decisión importante, pregúntame antes.

ENTREGABLES
- Estructura del repositorio con backend, frontend y scripts SQL de las dos bases (esquema, roles y datos ficticios).
- Pantalla React que lee incidentes de incidenthub_app a través de la API.
- docs/formato-logs.md con el formato de trazabilidad.
- README.md con los pasos verificados en Linux.
- Entradas nuevas en docs/decisions.md para cada decisión tomada (contexto, alternativas, criterio de elección, cómo se ha verificado y un límite), más una sección de próximos pasos.
```

## Comparación con lo que se hizo (revisión del 17 de diciembre)

Leyenda: ✅ cumple · 🔧 corregido el 17 dic tras la comparación · ⚠️ diferencia que hay que decidir · ❌ no se cumple.

| # | Lo que pide el prompt | Lo que hay en el repositorio | Estado |
|---|---|---|---|
| R1 | Proponer la estructura antes de tocar nada | La IA propuso un plan, pero creó `database/` sin preguntar; el equipo lo corrigió a `db/app`, `db/log` y `db/tests` | ⚠️ Se hizo, pero sin proponer la estructura exacta antes |
| R2 | Dos bases: `incidenthub_app` e `incidenthub_log` | Dos bases reales: `incidenthub_app` e **`incidenthub_audit`** | ⚠️ El nombre de la base de logs no coincide: decidir si se renombra a `incidenthub_log` |
| R2 | Esquema y datos ficticios **en cada base** | La app tenía esquema y datos; la de logs solo esquema | 🔧 Añadido `db/log/02-seed.sql` con 6 eventos ficticios |
| R3 | Usuarios SQL con mínimo privilegio, `REVOKE CONNECT FROM PUBLIC` y script que demuestre el fallo | `ih_app` (solo DML) e `ih_audit` (solo `INSERT`/`SELECT`), sin `CONNECT` cruzado; `db/tests/verify-permissions.sh` con 8 casos | ✅ |
| R4 | Tabla de eventos y `docs/formato-logs.md` con los valores de acción y resultado | Tabla `audit_event` con todos los campos pedidos, más `detail` y `source_ip`; documento con la lista cerrada de valores | ✅ |
| R5 | Esqueleto de Spring Boot; JPA para la app y JDBC parametrizado para los logs; capas separadas; filtro de id de petición | Todo presente (`AuditService` con `JdbcClient`, `RequestIdFilter`). Dos controladores usaban el repositorio directamente | 🔧 Añadido `UserService` entre los controladores y el repositorio |
| R6 | `GET /api/incidents` sin autenticación, de forma temporal y marcado con TODO | Se fue más allá: login con JWT desde el principio; `GET /api/incidents` llegó autenticado (issue #1) | ⚠️ Desviación hacia más seguridad; no hubo endpoint abierto temporal |
| R7 | Vite con proxy a 8080 y pantalla que **lista incidentes** | Proxy hecho; el 11 dic la pantalla mostraba el **perfil** (`/api/me`); la lista de incidentes llegó con la issue #2 | ⚠️ Mismo circuito React → API → SQL, con otro dato |
| R8 | README con comandos **verificados en Linux** | Comandos escritos para Linux; solo el script de permisos se ha ejecutado en Linux (WSL Ubuntu); el resto se ha probado en Windows | ❌ Pendiente: verificar en Linux |
| L | Sin dependencias innecesarias ni versiones sin fijar | Backend fijado por el BOM de Spring Boot 4.1.3; el frontend usaba rangos `^` | 🔧 Versiones exactas en `frontend/package.json` |
| L | Sin secretos | `.env` ignorado y `.env.example` con valores falsos; en los tests las credenciales son aleatorias | ✅ |
| L | Consultas parametrizadas | Spring Data JPA y `JdbcClient` con parámetros con nombre; ningún SQL concatenado | ✅ |
| L | Rama `feature/*` desde `develop` | Sí; `auth-perfiles` se creó encima de `bases-datos` porque depende de ella | ✅ |
| L | **No hacer push ni merge; proponer los mensajes de commit** | La IA hizo commits y push, con autorización dada en el chat («gestiónalo tú») | ❌ Distinto de lo pedido en este prompt; a partir de ahora se aplicará la regla del prompt de cada hito |
| L | Preguntar ante decisiones importantes | Se preguntó por Docker/instalación local, JDK y reparto; no se preguntó por el nombre de la base de logs ni por Nimbus frente a jjwt | ⚠️ Parcial |
| E | Entradas en `docs/decisions.md` | **No las escribe la IA**: el enunciado prohíbe usar IA en ese fichero. Material de partida en [../uso-ia.md](../uso-ia.md) | — Lo redacta el equipo |

## Conclusiones para los siguientes prompts

- Dar el contexto completo (documentos en `docs/referencia/`) **antes** de empezar evitó en el 18 dic varios de los desvíos del 11 dic.
- Cuanto más concreto es el prompt (nombres de bases, rutas, endpoints), menos decisiones toma la IA por su cuenta.
- La IA no puede cumplir el entregable «entradas en `decisions.md`»: se quita de los próximos prompts y se cambia por «lista de decisiones tomadas para que el equipo las redacte».
