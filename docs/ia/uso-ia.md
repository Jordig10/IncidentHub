# Uso de IA agéntica

> Este fichero lo genera la IA y lo revisa el equipo. **No es `docs/decisions.md`**: ese lo redacta el equipo sin IA, como exige el enunciado. Aquí queda el material del que partir: qué propuso la IA y qué falta que decida el equipo.

## Herramienta y metodología

- **Herramienta**: Claude Code (modelo Claude Opus 5.5) integrado en Visual Studio Code, con acceso al repositorio, a la terminal y a Docker de la máquina local.
- **Contexto que se le dio**: el enunciado de la AA1.2, el de la AA1.1, la memoria entregada en la AA1.1 (`informe.pdf`), el DFD en draw.io y el fichero de integrantes.
- **Forma de trabajo**:
  1. La IA lee el enunciado y propone un plan, con las correcciones a lo que había entendido el equipo.
  2. El equipo responde a las preguntas abiertas (Docker Compose, JDK 25, reparto 50/50) y aprueba el plan.
  3. La IA trabaja por ramas `feature/*`, una por issue, y hace commits pequeños con mensajes descriptivos.
  4. Cada paso se verifica ejecutándolo: script de permisos SQL, `./mvnw test` contra PostgreSQL real y un recorrido completo con `curl`. Las salidas se guardan en `docs/evidencias/`.
  5. El TDD se hace en commits separados (red → green → refactor), guardando la salida del test que falla.
  6. El equipo revisa el diff de cada PR antes de hacer el merge en GitHub.
- **Qué no se delega a la IA**: `docs/decisions.md`, la aceptación final de cada PR, y el código de las features asignadas a cada integrante (cada uno las hace con su propia sesión de IA y sus propios commits).
- **Evidencias del chat**: exportar el historial de la sesión de Claude Code (o capturas) a `docs/ia/sesiones/` con la fecha.

## Correcciones humanas durante la sesión del 16 dic

| El equipo dijo | Qué cambió |
|---|---|
| «La carpeta ya existía y se llama `db`» (con `app/` y `log/`) | Los scripts se movieron de `database/` a `db/app`, `db/log` y `db/tests` |
| «La carpeta `incidenthub/` ha aparecido y no sé por qué» | Era un resto de la compilación del proyecto antiguo (solo contenía `target/` vacío); se borró |
| «Si funciona en Windows, de momento basta» | Las pruebas se ejecutan en Windows; la de permisos SQL también en WSL Ubuntu. Queda pendiente verificar en Linux |
| «No entiendo bien las features y las issues» | Se añadió la explicación y los textos de las issues en `docs/planificacion.md` |

## Propuestas de la IA: pendientes de decidir por el equipo

Para cada una, el equipo debe indicar en `decisions.md` si se **acepta**, se **modifica** o se **descarta**, y por qué.

| # | Tema | Propuesta de la IA | Alternativas consideradas | Cómo se verificó | Límite conocido |
|---|---|---|---|---|---|
| 1 | Separar las dos bases | Un único contenedor PostgreSQL con dos *databases* y dos usuarios SQL (`ih_app`, `ih_audit`), cada uno con `CONNECT` solo a la suya | Dos contenedores PostgreSQL; dos *schemas* en una sola base (no cumple «dues bases separades») | `db/tests/verify-permissions.sh`: 8/8 | Un superusuario de PostgreSQL ve las dos bases; comparten disco y proceso |
| 2 | Quién crea el esquema | Los scripts SQL de `db/` los ejecuta el superusuario al arrancar; la app solo tiene DML y Hibernate solo valida (`ddl-auto=validate`) | Flyway o Liquibase con el usuario de la app (necesitaría permisos de DDL) | Test: `ih_app` no puede hacer `CREATE TABLE` | Los cambios de esquema obligan a recrear el volumen (`down -v`) |
| 3 | Registro inmutable | `ih_audit` solo tiene `INSERT`/`SELECT`; ningún endpoint edita eventos | Tabla con trigger; firma o encadenado de hashes (candidato al control criptográfico) | Test: `UPDATE` y `DELETE` denegados | Quien tenga el superusuario puede modificar el registro |
| 4 | Librería JWT | Nimbus a través de `spring-boot-starter-oauth2-resource-server` | jjwt 0.12.6+ (elegida en la AA1.1) con un filtro propio | 12 tests: firma manipulada da 401, logout da 401 | **Desviación de la AA1.1**: hay que decidir si se acepta |
| 5 | Dónde guarda React el token | Solo en memoria (variable del módulo) | `localStorage`; cookie HttpOnly con refresh token (AA1.1) | Revisión de código | Al recargar la página hay que volver a entrar |
| 6 | Logout con JWT | Lista de `jti` revocados en memoria hasta que caducan | Sin revocación (el AA1.1 lo aceptaba como riesgo); tabla en base de datos | Test `logoutRevokesToken` | Se pierde al reiniciar; no sirve con varias instancias |
| 7 | Hash de contraseñas | BCrypt con coste 12 (Spring Security) | Argon2id (requiere BouncyCastle) | Login con los hashes del seed | Coste fijo; BCrypt solo usa los primeros 72 bytes |
| 8 | Fallo del registro | Si escribir en la base interna falla, se registra en el log del servidor y la petición continúa | Fallar de forma cerrada: devolver 500 | No probado | Podría perderse un evento sin que el usuario lo note |
| 9 | Tests | Integración con Testcontainers usando los mismos scripts de `db/` | H2 en memoria (no prueba PostgreSQL ni los permisos) | `./mvnw test` | Necesita Docker para ejecutar los tests |
| 10 | Enumeración de usuarios | Mismo mensaje y mismo tiempo (hash ficticio) si el usuario no existe | Mensajes distintos | Test `unknownUser` | No hay limitación de intentos (fuerza bruta) |
| 11 | Registro de login fallido | Se guarda `actor_id` si el usuario existe, pero nunca el texto escrito | Guardar el nombre de usuario escrito | Test `loginFailedIsAudited` | — |

## Propuestas de la IA descartadas o corregidas por el equipo

| Propuesta | Decisión | Motivo |
|---|---|---|
| Carpeta `database/` | Corregida a `db/` | El equipo ya había creado `db/app` y `db/log` |
| La IA redacta `decisions.md` con la estructura Contexto / Requerimientos / Limitaciones / Entregables | Descartada por la propia IA | El enunciado prohíbe usar IA en ese fichero; además pide contexto, alternativas, criterio, verificación y límite |
| Rama de frontend construida encima de `feature/auth-perfiles` | Descartada por el equipo | Se mantiene la rama saliendo de `develop`, como pide GitFlow |

## Registro de sesiones

| Fecha | Quién dirige | Qué se hizo | Commits |
|---|---|---|---|
| 16 dic | Jordi | Bases de datos, autenticación, TDD ciclo 1, pantalla de login, documentación | Autor: Jordig10 |
| 16 dic | **Sergi** (pair programming por AnyDesk, en el equipo y con la cuenta de Claude de Jordi) | Incidentes con TDD (red → green) y vistas de incidentes. Sergi dio las instrucciones y aprobó cada commit; los commits y el push se hicieron con **su** identidad y **su** cuenta de GitHub (`sergi-pons44`), que se borraron del equipo al acabar | Autor: Sergi Pons Llufriu |
| 17 dic | Jordi | Prompt estructurado del hito del 11 dic y comparación con lo hecho ([prompts/hito-11dic.md](prompts/hito-11dic.md)); correcciones derivadas; issues y PR | Autor: Jordig10 |

## Cambio de metodología (17 dic)

- **Prompts estructurados**: cada hito empieza con un prompt CONTEXTO / REQUERIMIENTOS / LIMITACIONES / ENTREGABLES, el formato que recomendó el profesor. Se guardan en `docs/ia/prompts/`. El del 11 dic se escribió después del trabajo y se usó para revisarlo.
- **Autoría de los commits**: el equipo decidió no incluir líneas `Co-Authored-By` de la IA en los commits. Se quitaron de las ramas `feature/*` reescribiendo el historial antes de abrir las PR (autor y fecha originales conservados). El uso de la IA queda explicado en este documento en lugar de en cada commit.
- **Commits y push**: el prompt del 11 dic pide que la IA proponga los mensajes y que el equipo haga los commits. En las sesiones del 16 y 17 dic la IA los hizo con autorización explícita en el chat; en los siguientes hitos se seguirá la regla que diga el prompt de cada uno.
- **Historial completo**: el fichero de la sesión de Claude Code (`.jsonl`) y las capturas se guardan en `docs/ia/sesiones/`.
