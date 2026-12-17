# Decisiones técnicas y prompts de cada etapa

Para cada etapa del proyecto escribimos un prompt con la misma estructura (CONTEXTO, REQUERIMIENTOS, LIMITACIONES y ENTREGABLES) y se lo damos a la IA agéntica que usamos, Claude Code dentro de Visual Studio Code. Debajo de cada prompt apuntamos las decisiones que fuimos tomando como equipo durante esa etapa.

---

## 11 de diciembre: ponemos en marcha el proyecto y la web ya lee datos

### Prompt

Esta etapa la empezamos con un prompt bastante informal. El 17 de diciembre lo reescribimos con esta estructura y comparamos lo que habíamos pedido con lo que realmente obtuvimos.

```text
CONTEXTO
Somos el Jordi y Sergi y estamos desarrollando IncidentHub para la actividad AA1.2. Es un gestor de incidencias de seguridad pensado para pymes, con tres perfiles: el Empleado, que reporta incidentes y ve los suyos; el Analista, que los gestiona; y el Administrador, que se encarga de los usuarios y los roles. Partimos del diseño que hicimos en el AA1.1, que tienes en docs/referencia/informe_AA1.1.pdf, y del enunciado, que está en docs/referencia/AA1.2_Desenvolupament_Segur.pdf. Léelos antes de empezar.
El stack ya lo fijamos en el AA1.1: Java 25, Spring Boot 4.1.3 con Maven Wrapper, React 19 con Vite y PostgreSQL 18. Todo tiene que funcionar en local y en Linux, sin depender de servicios externos.
En esta etapa queremos tener la base del proyecto: la estructura, las dos bases de datos separadas y un primer circuito React -> API -> SQL.

REQUERIMIENTOS
Por orden:
1. Antes de tocar nada, revisa lo que ya hay en el repositorio y propónnos una estructura final con las carpetas backend/, frontend/, db/app/, db/log/ y docs/, además del README.md.
2. Necesitamos dos bases de datos PostgreSQL separadas (R07), no dos tablas dentro de la misma: incidenthub_app, donde van las cuentas, los roles, los incidentes, los estados, los comentarios y los metadatos de los ficheros, e incidenthub_log, que solo guarda los eventos de trazabilidad. Para cada una prepara un script con el esquema y otro con datos ficticios, que incluya tres cuentas de ejemplo (una por perfil) y algunos incidentes.
3. Cada base tiene que tener su propia cuenta SQL con el mínimo privilegio: una para la base de la app y otra para la base de logs que solo pueda insertar y leer. Quita el permiso CONNECT que PostgreSQL da por defecto a PUBLIC, para que la cuenta de la app no pueda conectarse a incidenthub_log, e incluye un script o un comando que demuestre que ese acceso falla.
4. La tabla de eventos de incidenthub_log debe guardar la fecha y hora, la acción, el resultado, el identificador de la petición y, cuando tenga sentido, el id del actor y el del recurso, pero nunca contraseñas, tokens ni cuerpos de petición. Documenta este formato, con los valores posibles de acción y de resultado, en docs/formato-logs.md.
5. Configura dos fuentes de datos, separa bien el controlador, el servicio, el repositorio, el modelo y los DTOs, y añade un filtro que asigne un identificador a cada petición.
6. Como primer endpoint, GET /api/incidents tiene que devolver la lista de incidentes de ejemplo. De momento va sin autenticación, así que configura Spring Security de forma temporal solo para ese endpoint y déjalo marcado con un TODO.
7. La estructura del frontend ya esta generada, pon un proxy de desarrollo hacia el backend (puerto 8080) y una pantalla que muestre la lista de incidentes que llega de la API. React nunca debe acceder directamente a las bases ni a los ficheros.
8. Escribe en el README.md los comandos, verificados en Linux, para crear las dos bases y sus roles, cargar los datos ficticios y arrancar el backend y el frontend.

LIMITACIONES
- Respeta la arquitectura que ya existe y los identificadores R01-R07 del AA1.1.
- No añadas dependencias innecesarias ni dejes versiones sin fijar.
- No subas ningún secreto: las credenciales van en un fichero local ignorado por Git, y en el repositorio solo queda un fichero de ejemplo con valores falsos.
- Todas las consultas SQL tienen que ser parametrizadas.
- Comenta el código y mantén una estructura de componentes clara.
- Trabaja en una rama feature/* creada desde develop.
- Si algo del enunciado es ambiguo o tienes que tomar una decisión importante, pregúntanos antes.

ENTREGABLES
- La estructura del repositorio con el backend, el frontend y los scripts SQL de las dos bases (esquema, roles y datos ficticios).
- Una pantalla de React que lea los incidentes de incidenthub_app a través de la API.
- El documento docs/formato-logs.md con el formato de la trazabilidad.
- El README.md con los pasos verificados en Linux.
- Nuevas entradas en docs/decisions.md para cada decisión tomada (contexto, alternativas, criterio de elección, cómo se ha verificado y un límite), junto con una sección de próximos pasos.
```

### Decisiones del equipo durante esta etapa

- Decidimos que en la raíz del repositorio solo estén `backend/`, `db/`, `docs/` y `frontend/`. Los scripts SQL los dejamos en `db/` (`db/app`, `db/log` y `db/tests`), que es la carpeta que ya existía, en lugar de crear una nueva `database/`. También borramos una carpeta `incidenthub/` que había aparecido en la raíz sin ningún motivo.
- Las bases de datos las levantamos con Docker Desktop y Docker Compose, en un único contenedor de PostgreSQL con las dos bases separadas y los datos ficticios.
- De momento probamos desde Windows, y para las pruebas en Linux usamos WSL con Ubuntu.
- Siguiendo GitFlow, `develop` tiene que acabar integrando todo el trabajo, y siempre a través de PR vinculadas a una issue.
- El prompt de esta etapa lo escribimos después de hacer el trabajo, siguiendo la estructura que nos recomendó el profesor. A partir de ahora, cada etapa empezará con un prompt de este tipo.

---

## 18 de diciembre: cada perfil puede entrar y hacer sus tareas

### Prompt

```text
CONTEXTO
Seguimos con el proyecto. Ya tenemos la estructura de la etapa anterior: dos bases PostgreSQL separadas (incidenthub_app e incidenthub_log) con roles de mínimo privilegio, un backend en Spring Boot con dos fuentes de datos y un frontend en React con Vite con una pantalla que lista los incidentes. Antes de empezar, revisa el repositorio, docs/decisions.md y docs/referencia/.
En esta etapa queremos que los tres perfiles puedan hacer sus recorridos principales, con los permisos comprobados en el servidor, y hacer el primer ciclo TDD.

REQUERIMIENTOS
Por orden:
1. Queremos que cada usuario pueda iniciar y cerrar sesión con su propio usuario y contraseña (R01), usando JWT de vida corta como decidimos en el AA1.1 y añadiendo la librería jjwt con la versión fijada. Las contraseñas se guardan con el PasswordEncoder de Spring (BCrypt), y los datos ficticios tienen que incluir las tres cuentas de ejemplo.
2. En cada operación protegida, la API tiene que comprobar quién es el usuario, qué rol tiene y si puede acceder a ese recurso en concreto; por ejemplo, un empleado solo puede acceder a sus propios incidentes. El control de permisos nunca puede quedarse solo en React.
3. Cada perfil tiene que poder hacer su recorrido completo (R02 y R03): el empleado crea un incidente y consulta solo los suyos, el analista ve todos los incidentes, se asigna uno, cambia su estado y añade un comentario, y el administrador crea un usuario y le cambia el rol.
4. Los incidentes siguen el flujo Reportado -> Triado -> En investigación -> Contenido -> Cerrado, con la posibilidad de reabrirlos. El servidor valida los datos de entrada y las transiciones que puede hacer cada perfil, y si una transición no es válida devuelve un error.
5. En incidenthub_log hay que guardar, con el formato de docs/formato-logs.md, como mínimo cada inicio de sesión fallido y cada cambio de estado.
6. El frontend necesita una pantalla de login y una vista para cada perfil con sus acciones, y tiene que mostrar los errores de la API de forma que se entiendan.
7. Haz el primer ciclo TDD sobre los permisos y el contrato HTTP en tres pasos separados. Primero, en Red, escribe solo las pruebas y para, como mínimo tienen que comprobar que un empleado que pide el incidente de otro recibe un 403, que un empleado que intenta cambiar un estado recibe un 403, que una transición no permitida devuelve un error, que una petición sin token recibe un 401 y que los casos válidos devuelven 200 o 201. Después, en Green, implementa lo mínimo para que pasen y, por último, en Refactor, mejora el código sin cambiar su comportamiento. Avísanos al final de cada paso para hacer un commit distinto en cada uno.
8. Documenta en docs/api.md las operaciones principales: qué datos reciben, qué permisos piden, qué responden y qué errores pueden devolver.

LIMITACIONES
- Respeta la arquitectura que ya existe y los identificadores R01-R07.
- No añadas dependencias innecesarias y fija sus versiones.
- Usa siempre consultas parametrizadas. Nunca registres contraseñas, tokens ni cuerpos de petición, ni los muestres en los errores.
- No dejes ningún secreto en el repositorio, tampoco la clave de firma del JWT.
- Las pruebas se ejecutan en Linux local, con datos ficticios y sin servicios externos.
- Comenta el código y mantén una estructura de componentes clara.
- Trabaja en ramas feature/* creadas desde develop, una por funcionalidad.
- Si tienes que tomar una decisión importante o algo no queda claro, pregúntanos antes.

ENTREGABLES
- El login y los recorridos completos de los tres perfiles, con los permisos comprobados en el servidor.
- Los eventos de inicio de sesión fallido y de cambio de estado guardados en incidenthub_log.
- Las pruebas del primer ciclo TDD, con commits separados para Red, Green y Refactor.
- El documento docs/api.md con el contrato de la API.
- El README.md actualizado con los tres comandos de prueba (orden, resultado esperado y resultado obtenido) y las tres cuentas de ejemplo.
- Nuevas entradas en docs/decisions.md (contexto, alternativas, criterio, verificación y límite), junto con los próximos pasos.
```

### Decisiones del equipo durante esta etapa

- Para los JWT nos quedamos con Nimbus, que ya viene con Spring Security (`spring-boot-starter-oauth2-resource-server`), en lugar de añadir jjwt, porque tener dos librerías de JWT sería una dependencia innecesaria.
- La base interna se llama `incidenthub_log`, con el usuario SQL `ih_log`, tal como pusimos en el prompt. Antes se llamaba `incidenthub_audit`.
- Cuando un empleado pide un incidente que no es suyo, la API responde ahora con un 403 y registra `ACCESS_DENIED`. Antes respondía con un 404.
- En esta etapa la interfaz es la mínima necesaria para hacer los recorridos. Más adelante la trabajaremos a fondo, con una librería de componentes.
- Como evidencias guardamos capturas de lo que ve y puede hacer cada perfil, además de la salida de las pruebas.
- En `docs/` solo ponemos lo que pide el enunciado: las decisiones, el contrato de la API, el modelo de las bases, la trazabilidad, los DFD y las evidencias.
