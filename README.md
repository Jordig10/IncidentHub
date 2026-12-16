# IncidentHub

Gestor de incidentes de seguridad para organizaciones pequeñas (AA1.2 · Programación Segura · ENTI-UB, curso 2026-27).
Un **Empleado** reporta incidentes, un **Analista** los gestiona y un **Administrador** gestiona usuarios y consulta el registro interno.

## Equipo

| Integrante | GitHub | Responsabilidad principal (ver [docs/planificacion.md](docs/planificacion.md)) |
|---|---|---|
| Jordi Gómez Tomé | Jordig10 | Bases de datos, autenticación y perfiles, pantalla de login, TDD ciclo 1 |
| Sergi Pons Llufriu | _(usuario)_ | Incidentes y estados, vistas de incidentes, DFD actualizado, trazabilidad |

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
db/log                Esquema de la base interna de registro (incidenthub_audit)
db/tests              Prueba de permisos SQL de las dos bases
docs                  Documentación y evidencias
```

## Puesta en marcha (Linux)

Requisitos: Docker con Compose, JDK 25 y Node.js 24.

```bash
# 1. Configuración local (las contraseñas NO se suben al repositorio)
cp .env.example .env
sed -i "s|^POSTGRES_SUPERUSER_PASSWORD=.*|POSTGRES_SUPERUSER_PASSWORD=$(openssl rand -hex 16)|; \
        s|^APP_DB_PASSWORD=.*|APP_DB_PASSWORD=$(openssl rand -hex 16)|; \
        s|^AUDIT_DB_PASSWORD=.*|AUDIT_DB_PASSWORD=$(openssl rand -hex 16)|; \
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

## Cuentas de demostración (ficticias)

| Usuario | Contraseña | Perfil | Acción propia |
|---|---|---|---|
| `empleado1` | `Empleado1!` | Empleado | Reportar incidentes y ver los suyos |
| `empleado2` | `Empleado2!` | Empleado | (segundo empleado para probar el acceso a incidentes ajenos) |
| `analista1` | `Analista1!` | Analista | Cambiar el estado de los incidentes |
| `admin1` | `Admin1!` | Administrador | Ver usuarios y el registro interno |

## Pruebas

| Orden | Qué prueba | Esperado |
|---|---|---|
| `sh db/tests/verify-permissions.sh` | R07: cada usuario SQL solo accede a su base y con permisos mínimos | 8 OK, `Fallos: 0` |
| `cd backend/incidenthub && ./mvnw test` | Contrato HTTP, permisos por rol, registro interno (PostgreSQL real con Testcontainers; necesita Docker) | `BUILD SUCCESS` |
| `cd frontend && npm run lint && npm run build` | El frontend compila | sin errores |

Resultados obtenidos, con fecha y commit: [docs/pruebas.md](docs/pruebas.md).

## Documentación

- [Planificación, issues y criterios de aceptación](docs/planificacion.md)
- [Trazabilidad AA1.1 → amenazas → controles → pruebas](docs/trazabilidad.md)
- [Contrato de la API](docs/api.md)
- [Formato del registro interno](docs/formato-logs.md)
- [Uso de IA agéntica](docs/ia/uso-ia.md)
- `docs/decisions.md`: lo redacta el equipo **sin IA**, como pide el enunciado.
