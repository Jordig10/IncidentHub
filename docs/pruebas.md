# Registro de pruebas

Cada fila indica la orden, lo esperado, lo obtenido y dónde está la evidencia. Al ejecutar una prueba nueva se añade una fila.

| Fecha | Rama / PR | Orden | Esperado | Obtenido | Entorno | Evidencia |
|---|---|---|---|---|---|---|
| 2026-12-16 | feature/bases-datos | `sh db/tests/verify-permissions.sh` | 8 OK, 0 fallos | 8 OK, 0 fallos | WSL Ubuntu (Linux 6.18) | [r07-permisos-bd.txt](evidencias/r07-permisos-bd.txt) |
| 2026-12-16 | feature/auth-perfiles (TDD 1 red) | `./mvnw test -Dtest=AdminAccessTest` | Falla (no existe el endpoint) | 5 tests, 4 fallos (404) | Windows 11, JDK 25 | [ciclo1-red.txt](evidencias/tdd/ciclo1-red.txt) |
| 2026-12-16 | feature/auth-perfiles (TDD 1 green) | `./mvnw test` | Todo pasa | 12/12 | Windows 11, JDK 25 | [ciclo1-green.txt](evidencias/tdd/ciclo1-green.txt) |
| 2026-12-16 | feature/auth-perfiles (TDD 1 refactor) | `./mvnw test` | Todo sigue pasando | 12/12 | Windows 11, JDK 25 | [ciclo1-refactor.txt](evidencias/tdd/ciclo1-refactor.txt) |
| 2026-12-16 | auth-perfiles + frontend-login | Recorrido con `curl` a través del proxy de Vite | 401 en el login fallido, `/api/me` para los 3 perfiles, 403 si no es admin, el logout invalida el token | Como se esperaba | Windows 11 + Docker | [hito-11dic-e2e.txt](evidencias/hito-11dic-e2e.txt) |

**Pendiente**: ejecutar `./mvnw test` en Linux (lo exige el enunciado). Un integrante distinto de quien hizo la build debe hacerlo en otra máquina o máquina virtual antes del 30 de diciembre.
