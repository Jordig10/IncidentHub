# Decisiones técnicas y prompts de cada hito

Cada hito empieza con un prompt estructurado (CONTEXTO, REQUERIMIENTOS, LIMITACIONES, ENTREGABLES) que el equipo da a la IA agéntica (Claude Code en Visual Studio Code). Debajo de cada prompt están las decisiones que tomó el equipo durante ese hito.

---

## Hito 11 de diciembre: dos bases de datos y primer circuito React → API → SQL

### Prompt

El trabajo de este hito se empezó con un prompt informal. El 17 de diciembre el equipo lo reescribió con esta estructura y comparó lo pedido con lo obtenido.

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

### Decisiones del equipo durante el hito

- **Estructura del repositorio.** En la raíz solo van `backend/`, `db/`, `docs/` y `frontend/`. Los scripts SQL van en `db/` (`db/app`, `db/log` y `db/tests`), la carpeta que ya existía, y no en una carpeta nueva `database/`. Se borró una carpeta `incidenthub/` que había aparecido en la raíz sin motivo.
- **Bases de datos en Docker.** Docker Desktop con Docker Compose y datos ficticios: un contenedor PostgreSQL con las dos bases separadas.
- **Entorno de pruebas.** De momento se prueba desde Windows. Para las pruebas en Linux se usa WSL (Ubuntu).
- **GitFlow.** `develop` debe acabar integrando todo, siempre mediante PR vinculadas a una issue.
- **Reparto de trabajo.** Reparto 50/50 entre Jordi y Sergi de commits, issues y PR, con autoría identificable. Los commits de Sergi los hace él con su propia cuenta de GitHub. Se hicieron en una sesión conjunta (Sergi conectado por AnyDesk) y después se quitaron sus credenciales del ordenador.
- **Prompts estructurados.** El prompt de este hito se escribió con la estructura que recomendó el profesor, después de hacer el trabajo. A partir de este hito, cada hito empieza con un prompt de este tipo.
- **La IA no es coautora de los commits.** Se reescribió el historial (rebase) para quitar la línea `Co-Authored-By` de la IA de todos los commits, y no se añade en los nuevos.

---

## Hito 18 de diciembre: recorridos con los tres perfiles, permisos en el servidor y primer ciclo TDD

### Prompt

```text
CONTEXTO
Seguimos con IncidentHub (Grup 2, AA1.2). Ya existe la estructura del hito anterior: dos bases PostgreSQL separadas (incidenthub_app e incidenthub_log) con roles de mínimo privilegio, backend en Spring Boot 4.1 con dos fuentes de datos, frontend en React con Vite y una pantalla que lista incidentes. Revisa el repositorio, docs/decisions.md y docs/referencia/ antes de empezar.
En este hito queremos los recorridos principales con los tres perfiles, los permisos comprobados en el servidor y el primer ciclo TDD.

REQUERIMIENTOS
Por orden:
1. Autenticación (R01). Inicio y cierre de sesión con usuario y contraseña propios, usando JWT de vida corta como decidimos en el AA1.1 (añade la librería jjwt con versión fijada). Las contraseñas se guardan con el PasswordEncoder de Spring (BCrypt). Actualiza los datos ficticios con las tres cuentas de ejemplo.
2. Autorización. En cada operación protegida la API comprueba identidad, rol y permiso sobre el recurso concreto (que un empleado solo acceda a sus incidentes). Nada de control de permisos solo en React.
3. Recorridos completos con los tres perfiles (R02 y R03):
   - Empleado: crea un incidente y consulta solo los suyos.
   - Analista: ve todos los incidentes, se asigna uno, cambia su estado y añade un comentario.
   - Administrador: crea un usuario y cambia su rol.
4. Estados. Flujo Reportado → Triado → En investigación → Contenido → Cerrado, con reapertura. Valida en el servidor los datos de entrada y las transiciones permitidas según el perfil; una transición inválida devuelve un error claro.
5. Registro interno. Guarda en incidenthub_log, con el formato de docs/formato-logs.md, como mínimo cada inicio de sesión fallido y cada cambio de estado.
6. Frontend. Pantalla de login y una vista por perfil con sus acciones. Muestra los errores de la API de forma comprensible.
7. Primer ciclo TDD sobre permisos y contrato HTTP, en tres pasos separados:
   - Red: escribe primero las pruebas y para. Casos mínimos: un empleado que pide el incidente de otro recibe 403; un empleado que intenta cambiar un estado recibe 403; una transición no permitida devuelve error; peticiones sin token reciben 401; y los casos válidos devuelven 200/201.
   - Green: implementa lo mínimo para que pasen.
   - Refactor: mejora el código sin cambiar el comportamiento.
   Avísame al final de cada paso para hacer un commit distinto en cada uno.
8. Documenta en docs/api.md las operaciones principales: datos de entrada, permisos, respuestas y errores.

LIMITACIONES
- Respeta la arquitectura existente y los identificadores R01-R07.
- No incluyas dependencias innecesarias y fija sus versiones.
- Consultas parametrizadas siempre. Nunca registres contraseñas, tokens ni cuerpos de petición, ni los muestres en errores.
- Ningún secreto (clave de firma del JWT incluida) en el repositorio.
- Las pruebas se ejecutan en Linux local con datos ficticios y sin servicios externos.
- Comenta el código y mantén una estructura de componentes clara.
- Trabaja en ramas feature/* desde develop, una por funcionalidad. No hagas push ni merge; propónme los mensajes de commit.
- Si tienes que tomar una decisión importante o algo no queda claro, pregúntame antes.

ENTREGABLES
- Login y recorridos completos de los tres perfiles, con permisos en el servidor.
- Eventos de login fallido y cambio de estado guardados en incidenthub_log.
- Pruebas del primer ciclo TDD, con los commits Red, Green y Refactor separados.
- docs/api.md con el contrato de la API.
- README.md actualizado con los tres comandos de prueba (orden, resultado esperado y resultado obtenido) y las tres cuentas de ejemplo.
- Entradas nuevas en docs/decisions.md (contexto, alternativas, criterio, verificación y límite) y próximos pasos.
```

### Decisiones del equipo durante el hito

- **Librería JWT.** Se mantiene Nimbus, que ya viene con Spring Security (`spring-boot-starter-oauth2-resource-server`), en lugar de añadir jjwt. Tener dos librerías de JWT sería una dependencia innecesaria.
- **Nombre de la base de registro.** La base interna se llama `incidenthub_log`, con el usuario SQL `ih_log`, como en el prompt. Antes se llamaba `incidenthub_audit`.
- **Incidente de otro empleado.** Si un empleado pide un incidente que no es suyo, la API responde 403 y registra `ACCESS_DENIED`. Antes respondía 404.
- **Frontend mínimo.** En este hito la interfaz es la mínima para hacer los recorridos. Más adelante se trabajará en profundidad, con una librería de componentes.
- **Evidencias con capturas.** Se guardan capturas de lo que ve y puede hacer cada perfil, además de la salida de las pruebas.
- **Documentación imprescindible.** En `docs/` solo va lo que pide el enunciado: decisiones, contrato de la API, modelo de las bases, trazabilidad, DFD y evidencias.
- **Sesión conjunta para la parte de Sergi.** El ciclo TDD de permisos sobre el incidente y las pantallas por perfil los hace Sergi con su cuenta, en una sesión conjunta.
