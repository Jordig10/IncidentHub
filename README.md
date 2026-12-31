# IncidentHub

Gestor de incidentes de seguridad para organizaciones pequeñas (AA1.2 · Programación Segura · ENTI-UB, curso 2026-27).
Un **Empleado** reporta incidentes, un **Analista** los gestiona y un **Administrador** gestiona usuarios y consulta el registro interno.

## Equipo

| Integrante | GitHub | Responsabilidad principal |
|---|---|---|
| Jordi Gómez Tomé | Jordig10 | Bases de datos, autenticación, gestión de usuarios (TDD), pantalla de login, prueba de XSS, actualización del DFD, documentación |
| Sergi Pons Llufriu | sergi-pons44 | Incidentes y estados, permisos sobre el incidente (TDD), vistas por perfil, archivos y su cifrado (TDD) |

## Versiones

| Componente | Versión |
|---|---|
| Java (JDK) | 25 |
| Spring Boot / Spring Security / Hibernate | 4.1.3 / 7.1.3 / 7.4.15 |
| PostgreSQL (imagen Docker) | 18.6-alpine |
| Node.js / React / Vite | 24 LTS / 19.3 / 8.4 |
| Mantine / iconos de Tabler (diseño de la web) | 9.9.3 / 3.65.0 |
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
```

## Puesta en marcha (Linux)

Requisitos: Git, Docker con Compose, JDK 25 y Node.js 24. Puertos libres: 5432, 8080 y 4173 (5173 para desarrollo).

La build está en `build/`, solo en la rama `release`. En Windows, los mismos comandos funcionan dentro de WSL con Ubuntu.

```bash
# 0. Clonar la versión que se entrega
git clone --branch release https://github.com/Jordig10/IncidentHub.git
cd IncidentHub

# 1. Configuración local (las contraseñas NO se suben al repositorio)
cp .env.example .env
sed -i "s|^POSTGRES_SUPERUSER_PASSWORD=.*|POSTGRES_SUPERUSER_PASSWORD=$(openssl rand -hex 16)|; \
        s|^APP_DB_PASSWORD=.*|APP_DB_PASSWORD=$(openssl rand -hex 16)|; \
        s|^LOG_DB_PASSWORD=.*|LOG_DB_PASSWORD=$(openssl rand -hex 16)|; \
        s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48)|; \
        s|^STORAGE_KEY=.*|STORAGE_KEY=$(openssl rand -base64 32)|" .env

# Si ya tenías un .env de antes, añade solo la clave de los archivos:
#   printf '\nSTORAGE_KEY=%s\n' "$(openssl rand -base64 32)" >> .env

# 2. Crear las dos bases, sus usuarios SQL y cargar los datos ficticios
docker compose up -d
sh db/tests/comprobar-permisos.sh        # esperado: "Fallos: 0"

# 3. Arrancar el backend, desde la raíz del proyecto (http://localhost:8080)
java -jar build/backend/incidenthub.jar

# 4. Arrancar la web, en otra terminal y desde la raíz del proyecto
cd frontend && npm ci && npx vite preview --outDir ../build/frontend
```

Abrir http://127.0.0.1:4173 y entrar con una de las cuentas de ejemplo. `Ctrl+C` para cada programa y `docker compose down` para las bases.

Para pasar las pruebas, desde la raíz del proyecto:

```bash
(cd backend/incidenthub && ./mvnw test)                          # esperado: 63 pruebas y BUILD SUCCESS
(cd frontend && npm ci && npm run lint && npm run build)         # esperado: sin errores
```

### Para desarrollar

```bash
(cd backend/incidenthub && ./mvnw spring-boot:run)
(cd frontend && npm ci && npm run dev)                           # en otra terminal: http://127.0.0.1:5173
```

### Cómo se genera `build/`

```bash
(cd backend/incidenthub && ./mvnw clean package)
(cd frontend && npm ci && npm run build)
mkdir -p build/backend
cp backend/incidenthub/target/incidenthub-0.0.1-SNAPSHOT.jar build/backend/incidenthub.jar
rm -rf build/frontend && cp -r frontend/dist build/frontend
```

Reiniciar las bases desde cero: `docker compose down -v && docker compose up -d`.

## Cuentas de ejemplo (ficticias)

| Usuario | Contraseña | Perfil | Qué puede hacer |
|---|---|---|---|
| `empleado1` | `Empleado1!` | Empleado | Reportar incidentes; ver, comentar y adjuntar o descargar archivos solo en los suyos |
| `analista1` | `Analista1!` | Analista | Ver todos los incidentes, asignárselos, cambiar su estado, comentar y adjuntar o descargar archivos |
| `admin1` | `Admin1!` | Administrador | Crear usuarios, cambiar su rol y consultar el registro interno |
| `empleado2` | `Empleado2!` | Empleado | Segunda cuenta para probar que un empleado no accede a incidentes ajenos |

## Pruebas

| # | Orden | Qué prueba | Resultado esperado | Resultado obtenido (17 dic 2026) |
|---|---|---|---|---|
| 1 | `sh db/tests/comprobar-permisos.sh` | R07: cada usuario SQL solo accede a su base y con permisos mínimos | 8 líneas OK y `Fallos: 0` | 8 OK, 0 fallos en WSL Ubuntu: [permisos-bases-de-datos.txt](docs/evidencias/permisos-bases-de-datos.txt) |
| 2 | `cd backend/incidenthub && ./mvnw test` | Contrato HTTP, permisos por rol y por recurso, transiciones, subida, descarga y cifrado de archivos, registro interno. Usa un PostgreSQL real con los scripts de `db/` (Testcontainers; necesita Docker) | `BUILD SUCCESS`, 63 tests sin fallos | 31 dic 2026: 63/63 en Ubuntu (WSL): [arranque-build-ubuntu.txt](docs/evidencias/arranque-build-ubuntu.txt), y en Windows 11: [cifrado-archivos-green.txt](docs/evidencias/tdd/cifrado-archivos-green.txt). Antes del cifrado, 22 dic: 59/59 en un contenedor Linux: [archivos-incidente-green.txt](docs/evidencias/tdd/archivos-incidente-green.txt) |
| 3 | `cd frontend && npm ci && npm run lint && npm run build` | El frontend React compila y pasa el análisis de código | Sin errores | 31 dic 2026: sin errores en Linux y en Windows 11, con Node.js 24 |
| 4 | Recorrido en el navegador: el empleado crea un incidente con un archivo, el analista lo descarga y cambia el estado, y el administrador lo consulta | R04 y R05 de principio a fin, con los tres perfiles y los errores de tipo y tamaño | Cada perfil ve solo sus acciones, el archivo se descarga idéntico y todo queda en el registro interno | 31 dic 2026, con el diseño final: correcto en Chrome 159, Windows 11: [capturas](docs/evidencias/capturas/diseno-final/) |
| 5 | En el navegador, empleado1 comenta `<img src=x onerror=alert(1)>` y analista1 abre el incidente | E3: el texto del usuario no se ejecuta | Se lee como texto y no salta ninguna ventana | 31 dic 2026: correcto en Chrome 159, Windows 11: [captura](docs/evidencias/capturas/prueba-xss/comentario-se-ve-como-texto.png), PR [#36](https://github.com/Jordig10/IncidentHub/pull/36) |

Capturas de lo que ve y puede hacer cada perfil: [diseño final](docs/evidencias/capturas/diseno-final/). Con el diseño anterior: [hito del 18 de diciembre](docs/evidencias/capturas/hito-18dic/) y [archivos, 23 de diciembre](docs/evidencias/capturas/hito-23dic/).

Ciclos TDD (cada paso es un commit distinto):

| Ciclo | Red | Green | Refactor |
|---|---|---|---|
| Solo ADMIN accede a `/api/admin/*` (E8) | [27e7245](https://github.com/Jordig10/IncidentHub/commit/27e7245) | [53c6ea9](https://github.com/Jordig10/IncidentHub/commit/53c6ea9) | [b91a94a](https://github.com/Jordig10/IncidentHub/commit/b91a94a) |
| Alta de usuarios y cambio de rol (R01) | [d62d89f](https://github.com/Jordig10/IncidentHub/commit/d62d89f) | [1182381](https://github.com/Jordig10/IncidentHub/commit/1182381) | [64dc692](https://github.com/Jordig10/IncidentHub/commit/64dc692) |
| Permisos sobre el incidente (E2) | [f9e2a36](https://github.com/Jordig10/IncidentHub/commit/f9e2a36) | [09ce260](https://github.com/Jordig10/IncidentHub/commit/09ce260) | [4e4c9b3](https://github.com/Jordig10/IncidentHub/commit/4e4c9b3) |
| Archivos de un incidente (R04) | [f3b288a](https://github.com/Jordig10/IncidentHub/commit/f3b288a) | [f7102e4](https://github.com/Jordig10/IncidentHub/commit/f7102e4) | No hizo falta |
| Cifrado de los archivos (R04) | [fba083c](https://github.com/Jordig10/IncidentHub/commit/fba083c) | [5980928](https://github.com/Jordig10/IncidentHub/commit/5980928) | No hizo falta |

## Documentación

- [Decisiones y prompts de cada hito](docs/decisions.md). Los prompts conservan los nombres antiguos de algunos ficheros
- [Contrato de la API](docs/contrato-api.md)
- [Las dos bases de datos y el formato del registro interno](docs/bases-de-datos.md)
- [Trazabilidad con la AA1.1, estado de los hitos y riesgos](docs/trazabilidad-y-riesgos.md)
- [DFD editable](docs/dfd/Grup2_IncidentHub_DFD.drawio)
- Enunciado y diseño de partida: [docs/referencia](docs/referencia/)

## Uso de IA agéntica

El desarrollo se hace con Claude Code dentro de Visual Studio Code. Cada hito empieza con un prompt estructurado (CONTEXTO, REQUERIMIENTOS, LIMITACIONES, ENTREGABLES), recogido en [docs/decisions.md](docs/decisions.md) junto con las decisiones del equipo. La IA trabaja en ramas `feature/*`, escribe primero las pruebas (TDD) y deja evidencias de cada ejecución. El equipo revisa cada cambio, decide los puntos abiertos y hace la revisión cruzada de las PR antes de integrarlas en `develop`.
