# IncidentHub

Gestor de incidentes de seguridad para organizaciones pequeñas (AA1.2 · Programación Segura · ENTI-UB, curso 2026-27).
Un **Empleado** reporta incidentes, un **Analista** los gestiona y un **Administrador** gestiona usuarios y consulta el registro interno.

## Equipo

| Integrante | GitHub | Responsabilidad principal |
|---|---|---|
| Jordi Gómez Tomé | Jordig10 | Bases de datos, autenticación, gestión de usuarios (TDD), pantalla de login, documentación |
| Sergi Pons Llufriu | sergi-pons44 | Incidentes y estados, permisos sobre el incidente (TDD), vistas por perfil, DFD |

## Versiones

| Componente | Versión |
|---|---|
| Java (JDK) | 25 |
| Spring Boot / Spring Security / Hibernate | 4.1.3 / 7.1.3 / 7.4.15 |
| PostgreSQL (imagen Docker) | 18.6-alpine |
| Node.js / React / Vite | 24 LTS / 19.3 / 8.4 |
| Docker / Docker Compose | 29 / v5 |
| Testcontainers | 2.0.5 |

## Estructura

```
backend/incidenthub   API REST Spring Boot (controladores, servicios, repositorios)
frontend              SPA React (src/api = modelo, src/components = vistas, App = controlador)
db/app                Esquema y datos ficticios de la base de la aplicación (incidenthub_app)
db/log                Esquema y datos ficticios de la base interna de registro (incidenthub_log)
db/tests              Prueba de permisos SQL de las dos bases
docs                  Documentación y evidencias
scripts               Recorrido automático de la API con los tres perfiles
```

## Puesta en marcha (Linux)

Requisitos: Docker con Compose, JDK 25 y Node.js 24.

```bash
# 1. Configuración local (las contraseñas NO se suben al repositorio)
cp .env.example .env
sed -i "s|^POSTGRES_SUPERUSER_PASSWORD=.*|POSTGRES_SUPERUSER_PASSWORD=$(openssl rand -hex 16)|; \
        s|^APP_DB_PASSWORD=.*|APP_DB_PASSWORD=$(openssl rand -hex 16)|; \
        s|^LOG_DB_PASSWORD=.*|LOG_DB_PASSWORD=$(openssl rand -hex 16)|; \
        s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48)|" .env

# 2. Crear las dos bases, sus usuarios SQL y cargar los datos ficticios
docker compose up -d
sh db/tests/verify-permissions.sh        # esperado: "Fallos: 0"

# 3. Backend (http://localhost:8080)
cd backend/incidenthub && ./mvnw spring-boot:run

# 4. Frontend (http://127.0.0.1:5173), en otra terminal
cd frontend && npm ci && npm run dev
```

Reiniciar las bases desde cero: `docker compose down -v && docker compose up -d`.

## Cuentas de ejemplo (ficticias)

| Usuario | Contraseña | Perfil | Qué puede hacer |
|---|---|---|---|
| `empleado1` | `Empleado1!` | Empleado | Reportar incidentes, ver y comentar solo los suyos |
| `analista1` | `Analista1!` | Analista | Ver todos los incidentes, asignárselos, cambiar su estado y comentar |
| `admin1` | `Admin1!` | Administrador | Crear usuarios, cambiar su rol y consultar el registro interno |
| `empleado2` | `Empleado2!` | Empleado | Segunda cuenta para probar que un empleado no accede a incidentes ajenos |

## Pruebas

| # | Orden | Qué prueba | Resultado esperado | Resultado obtenido (17 dic 2026) |
|---|---|---|---|---|
| 1 | `sh db/tests/verify-permissions.sh` | R07: cada usuario SQL solo accede a su base y con permisos mínimos | 8 líneas OK y `Fallos: 0` | 8 OK, 0 fallos en WSL Ubuntu: [r07-permisos-bd.txt](docs/evidencias/r07-permisos-bd.txt) |
| 2 | `cd backend/incidenthub && ./mvnw test` | Contrato HTTP, permisos por rol y por recurso, transiciones, registro interno. Usa un PostgreSQL real con los scripts de `db/` (Testcontainers; necesita Docker) | `BUILD SUCCESS`, 38 tests sin fallos | 38/38 en Windows 11 con JDK 25: [tdd/](docs/evidencias/tdd/) |
| 3 | `node scripts/e2e-recorridos.mjs docs/evidencias/hito-18dic-recorridos.txt` (con una base recién creada, el backend y el frontend arrancados) | Recorridos de los tres perfiles a través del proxy de React: casos válidos (200/201) y rechazados (400, 401, 403, 404, 409) | `Resultado: todas las respuestas coinciden con lo esperado` | 23/23 coinciden y el registro no contiene contraseñas ni tokens: [hito-18dic-recorridos.txt](docs/evidencias/hito-18dic-recorridos.txt) |

Capturas de lo que ve y puede hacer cada perfil: [docs/evidencias/capturas/hito-18dic](docs/evidencias/capturas/hito-18dic/).

Ciclos TDD (cada paso es un commit distinto):

| Ciclo | Red | Green | Refactor |
|---|---|---|---|
| Solo ADMIN accede a `/api/admin/*` (E8) | [27e7245](https://github.com/Jordig10/IncidentHub/commit/27e7245) | [53c6ea9](https://github.com/Jordig10/IncidentHub/commit/53c6ea9) | [b91a94a](https://github.com/Jordig10/IncidentHub/commit/b91a94a) |
| Alta de usuarios y cambio de rol (R01) | [d62d89f](https://github.com/Jordig10/IncidentHub/commit/d62d89f) | [1182381](https://github.com/Jordig10/IncidentHub/commit/1182381) | [64dc692](https://github.com/Jordig10/IncidentHub/commit/64dc692) |
| Permisos sobre el incidente (E2) | rama `feature/incidentes-permisos` | | |

## Documentación

- [Decisiones y prompts de cada hito](docs/decisions.md)
- [Contrato de la API](docs/api.md)
- [Modelo de las dos bases](docs/modelo-bd.md) y [formato del registro interno](docs/formato-logs.md)
- [Trazabilidad con la AA1.1, estado de los hitos y riesgos](docs/trazabilidad.md)
- [DFD editable](docs/dfd/Grup2_IncidentHub_DFD.drawio)
- Enunciado y diseño de partida: [docs/referencia](docs/referencia/)

## Uso de IA agéntica

El desarrollo se hace con Claude Code dentro de Visual Studio Code. Cada hito empieza con un prompt estructurado (CONTEXTO, REQUERIMIENTOS, LIMITACIONES, ENTREGABLES), recogido en [docs/decisions.md](docs/decisions.md) junto con las decisiones del equipo. La IA trabaja en ramas `feature/*`, escribe primero las pruebas (TDD) y deja evidencias de cada ejecución. El equipo revisa cada cambio, decide los puntos abiertos y hace la revisión cruzada de las PR antes de integrarlas en `develop`.
