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

---

## 23 de diciembre: archivos adjuntos en los incidentes

Esta etapa la dividimos en dos partes, con un prompt para cada una: primero el servidor y después la web.

### Prompt de la primera parte

```text
CONTEXTO
Seguimos con IncidentHub. Ya funcionan el login, los tres perfiles, los permisos y el registro interno. Ahora toca la etapa del 19 al 23 de diciembre, que haremos en dos partes.
En esta primera parte queremos poder subir y descargar archivos en un incidente (R04). Solo la parte del servidor. La web y el cifrado los haremos después.
Antes de empezar, mira el repositorio, la carpeta docs/ y el enunciado, que está en docs/referencia/. La tabla evidences ya está creada, así que úsala y no cambies la base de datos si no hace falta.

REQUERIMIENTOS
Por orden:
1. Primero enséñanos un plan corto con lo que vas a hacer. Propón también la issue, con su criterio de aceptación.
2. Empieza por las pruebas y comprueba que fallan. Prueba lo que tiene que funcionar y también lo que se tiene que rechazar.
3. Haz que se pueda subir un archivo a un incidente. Pueden hacerlo el empleado que lo creó y los analistas. El administrador no.
4. Haz que se pueda descargar, con los mismos permisos. Comprueba que el archivo es de ese incidente. Siempre se tiene que descargar, nunca abrirse en el navegador.
5. Solo aceptamos PNG, JPEG y PDF, de 5 MB como máximo. Comprueba el contenido real del archivo, no te fíes del nombre ni de la extensión. Ten en cuenta si Spring, por defecto, solo deja subir 1 MB.
6. Guarda los archivos en storage/ con un nombre interno aleatorio (UUID). El nombre original solo se guarda en la base de datos. Si algo falla a medias, no dejes archivos sueltos.
7. Pon todo lo de guardar y leer archivos en una sola clase. Así luego será más fácil añadir el cifrado.
8. Al abrir un incidente, la API tiene que devolver también sus archivos: nombre, tipo, tamaño, quién lo subió y cuándo. No enseñes nunca el nombre interno ni la ruta.
9. Los errores tienen que ser claros: 400 si no hay archivo o está vacío, 413 si pesa demasiado y 415 si el tipo no vale. Ahora mismo un archivo muy grande daría un error 500, revísalo.
10. Guarda en el registro interno cada subida, cada descarga y cada archivo rechazado. Si alguien no tiene permiso, que quede como ACCESS_DENIED, igual que ahora.
11. Actualiza docs/api.md y docs/formato-logs.md con estos cambios.

LIMITACIONES
- Respeta la estructura que ya tenemos y los identificadores R01-R07.
- No toques la web ni añadas librerías nuevas.
- Reutiliza los permisos que ya existen, no los repitas.
- No guardes en el registro contraseñas, tokens, nombres de archivos ni su contenido.
- No leas el .env ni subas a Git nada de storage/.
- Las pruebas tienen que usar una carpeta temporal.
- Las pruebas de antes tienen que seguir funcionando. Pásalas también en Linux (WSL).
- No apuntes resultados que no hayas comprobado.
- Comenta el código de forma sencilla.
- Trabaja en una rama feature/* desde develop. Avísanos cuando las pruebas fallen, cuando pasen y cuando termines.
- Si tienes dudas, pregúntanos antes.

ENTREGABLES
- Subir y descargar archivos funcionando en la API, con sus permisos.
- Las subidas, descargas y rechazos guardados en el registro interno.
- Las pruebas y su resultado en docs/evidencias/ y en el README.md.
- La documentación actualizada.
- Un resumen corto de lo que has hecho y lo que falta.
```

### Prompt de la segunda parte

```text
CONTEXTO
Seguimos con la etapa del 19 al 23 de diciembre. El servidor ya permite subir y descargar archivos en un incidente.
Ahora queremos poder hacerlo desde la web. También tenemos que elegir qué vamos a cifrar y repartirnos lo que queda para Navidad.
Antes de empezar, mira lo que hicimos en la primera parte, la carpeta docs/ y el enunciado.

REQUERIMIENTOS
Por orden:
1. Primero enséñanos un plan corto. Propón también las issues, con su criterio de aceptación.
2. En la página de cada incidente, muestra sus archivos con el nombre, el tipo, el tamaño, quién lo subió y la fecha.
3. Añade la opción de subir y descargar archivos, según el perfil. El token no puede salir nunca en la URL.
4. El empleado también tiene que poder añadir un archivo al crear un incidente. Si falla la subida, avísale de que el incidente sí se ha creado.
5. Muestra errores que se entiendan, sobre todo si el archivo pesa demasiado o no es de un tipo permitido.
6. Prueba el recorrido entero. El empleado crea un incidente con un archivo, el analista lo descarga y cambia el estado, y el administrador lo ve en el registro.
7. Ayúdanos a elegir el control de criptografía, pero no lo programes todavía. Nuestra idea es cifrar los archivos guardados con AES-256-GCM. Compara hacerlo con Spring Security Crypto o con Google Tink, y también la opción de usar solo un HMAC. Explica dónde guardaríamos la clave, qué pasa si se pierde y qué no protege. Después para, que elegimos nosotros.
8. Actualiza el README.md y docs/trazabilidad.md. Apunta que borrar archivos queda fuera de esta versión.
9. Revisa el DFD. En la trazabilidad pone que hemos añadido el almacén D4, pero en el .drawio no está. Dinos qué falta y lo dibujamos nosotros.
10. Propón cómo repartirnos lo que queda del 24 al 30 de diciembre entre Jordi y Sergi, a partes iguales. Falta el cifrado con el segundo ciclo TDD, la prueba de XSS en el navegador, probarlo en otra máquina Linux, la documentación y la release.

LIMITACIONES
- Respeta la estructura que ya tenemos y los identificadores R01-R07.
- No te centres en el diseño, usa los estilos que ya hay.
- No añadas librerías nuevas ni programes el cifrado.
- Los permisos los decide siempre la API, la web solo esconde botones.
- No leas el .env ni subas a Git nada de storage/.
- Las pruebas de antes tienen que seguir funcionando.
- No apuntes resultados que no hayas comprobado.
- Comenta el código de forma sencilla.
- Trabaja en ramas feature/* desde develop, una para la web y otra para la documentación.
- Si tienes dudas, pregúntanos antes. No pongas como decisión nuestra algo que no hayamos decidido.

ENTREGABLES
- Subir y descargar archivos funcionando desde la web.
- Una lista de las capturas que tenemos que hacer.
- La comparación de las opciones de cifrado. Cuando elijamos, apúntalo en docs/decisions.md con el contexto, las alternativas, por qué lo elegimos, cómo lo comprobaremos y un límite.
- El README.md y la trazabilidad actualizados.
- El reparto de tareas del 24 al 30 de diciembre.
```

### Decisiones del equipo durante esta etapa

- Dividimos la etapa en dos partes: primero subir y descargar archivos en el servidor, y después en la web.
- Todo lo de guardar y leer archivos va en una sola clase, para que después sea más fácil añadir el cifrado.
- Borrar archivos queda fuera de esta versión.
- Como control de criptografía elegimos cifrar los archivos guardados con AES-256-GCM, usando Spring Security Crypto. Las alternativas eran Google Tink y usar solo un HMAC.

---

## 30 de diciembre: cifrado, prueba de XSS y documentación

### Prompt del cifrado

```text
CONTEXTO
Seguimos con IncidentHub. Los archivos de los incidentes se guardan en storage/ sin cifrar. Queremos cifrarlos con AES-256-GCM usando Spring Security Crypto, que ya lo tenemos. Este será nuestro segundo ciclo TDD.

REQUERIMIENTOS
1. Red: escribe solo las pruebas y comprueba que fallan. Son cuatro:
   - El archivo guardado en el disco no es igual que el original.
   - Al descargarlo sale igual que el original.
   - Si alguien cambia el archivo en el disco, no se puede descargar y queda como FAILURE en el registro interno.
   - Con otra clave no se puede leer.
   Para aquí y avísanos para hacer el commit.
2. Green: añade el cifrado dentro de FileStorage con AesGcmBytesEncryptor, lo justo para que pasen. Para otra vez y avísanos.
3. Refactor: limpia el código si hace falta. Si no hace falta, dilo.
4. La clave va en el .env y no puede ser la misma que la del JWT. Pon un ejemplo falso en .env.example y el comando para crearla en el README.md.
5. Guarda la salida de cada paso en docs/evidencias/tdd/.

LIMITACIONES
- No añadas librerías ni cambies la base de datos.
- Toca solo lo necesario.
- No leas el .env ni enseñes la clave en errores o registros.
- Las pruebas de antes tienen que seguir pasando.
- Trabaja en una rama feature/* desde develop.

ENTREGABLES
- Los archivos cifrados y las pruebas pasando.
- Las salidas de Red, Green y Refactor.
```

### Prompt de la prueba de XSS

```text
CONTEXTO
Nos falta comprobar en el navegador que un comentario con código no se ejecuta (amenaza E3).

REQUERIMIENTOS
1. Mira si React muestra siempre como texto lo que escribe el usuario.
2. Danos los pasos para probarlo con <img src=x onerror=alert(1)> en un comentario, y dinos qué captura hacer.
3. Cuando te digamos el resultado, actualiza la fila de E3 en docs/trazabilidad.md.

LIMITACIONES
- No cambies código si no hay ningún fallo. Si lo hay, avísanos antes.
- Trabaja en una rama feature/* desde develop.

ENTREGABLES
- Los pasos de la prueba.
- La trazabilidad actualizada.
```

### Prompt de la documentación

```text
CONTEXTO
El cifrado y la prueba de XSS ya están. Queremos dejar la documentación al día antes de entregar. El enunciado está en docs/referencia/.

REQUERIMIENTOS
1. Compara lo que pide el enunciado con lo que tenemos y dinos en una lista corta qué falta.
2. Actualiza el README.md y los documentos de docs/ solo donde haga falta: cifrado, DFD, pruebas, estado de las etapas, retrasos y riesgos.
3. En docs/decisions.md, ayúdanos a completar las decisiones más importantes con el contexto, las alternativas, por qué la elegimos, cómo lo comprobamos y un límite. Pregúntanos lo que no sepas.

LIMITACIONES
- No toques el código.
- No inventes decisiones ni resultados.
- Escribe sencillo y corto.
- Trabaja en una rama feature/* desde develop.

ENTREGABLES
- La lista de lo que falta.
- La documentación actualizada.
```

### Decisiones del equipo durante esta etapa

- El segundo ciclo TDD fue el del cifrado, parando después de Red y de Green para revisar.
- La prueba de XSS y sus capturas las hizo la IA, en lugar de seguir nosotros los pasos a mano.
- Cambiamos el DFD por la versión actualizada, que hicimos con Claude en el navegador.
- Pusimos nombres más claros a los ficheros y juntamos los dos documentos de las bases de datos.

---

## 31 de diciembre: diseño de la web y release

### Prompt del diseño

```text
CONTEXTO
Ya están todas las funcionalidades. Antes de la release queremos hacer la parte visual de la web con una librería de componentes. Claude en el navegador nos ha dado varias opciones con capturas, y nos quedamos con Mantine.

REQUERIMIENTOS
1. Usa Mantine, con modo claro y modo oscuro.
2. Dale dinamismo: que las cosas aparezcan poco a poco al entrar y al cambiar de pestaña, no de golpe.
3. Decora algo más la pantalla de inicio de sesión.
4. En el botón de modo claro y oscuro, que crezca un poco al pasar el cursor y que el cambio sea más dinámico.
5. En la pestaña de incidentes:
   - Que el incidente crezca un poco al pasar el cursor, para ver en cuál estás. Sin subrayar el título.
   - Que también crezcan las etiquetas de abiertos, sin asignar, en investigación y cerrados, y el botón de reportar incidente.
   - Que al filtrar con esas etiquetas la lista vuelva a aparecer, como al cambiar de pestaña.
   - Que el buscador y el filtro de estados marquen el borde en azul al pasar el cursor.
   - Que cada estado de la lista crezca un poco y se resalte en azul.
   - Que al quitar el filtro con la cruz se quite también el borde azul, y que la cruz destaque.
6. En cerrar sesión, que el botón se ponga azul o rojo y crezca un poco, y que avise antes de salir.
7. En el perfil, muestra más información de la cuenta y que también destaque con el cursor.
8. Cambia el icono de la pestaña del navegador.

LIMITACIONES
- Es un gestor de incidentes: que no quede recargado.
- La foto de perfil es un extra. Dinos si vale la pena.
- Si algo de lo que pedimos no es útil, dínoslo.

ENTREGABLES
- La web con el diseño nuevo.
- Las decisiones que vamos tomando, apuntadas.
```

### Prompt de la release

```text
CONTEXTO
Todo está en develop y queremos cerrar la versión. La rama release ya existe, pero le faltan los últimos cambios.

REQUERIMIENTOS
1. Comprueba que pasan todas las pruebas y que la web compila.
2. Danos los comandos para pasar develop a release.
3. Genera la build del backend y de la web en build/.
4. Busca la forma más simple de arrancar esa build en Linux y explícanosla antes de hacerla.
5. Escribe en el README.md los comandos desde clonar el proyecto hasta arrancarlo y pasar las pruebas.
6. Cuando Sergi lo haya probado en otra máquina Linux, danos los pasos para crear la etiqueta v1.0.0-aa1.2, publicar la release y pasarla a main y develop.

LIMITACIONES
- No añadas nada nuevo, solo arregla lo que no deje arrancar.
- Comprueba que no se sube el .env ni nada de storage/.
- No crees la etiqueta ni publiques nada, lo hacemos nosotros.

ENTREGABLES
- La build en build/.
- El README.md con los comandos.
- Los pasos para publicar la release.
```

### Decisiones del equipo durante esta etapa

- El diseño lo dejamos para el final, cuando ya funcionaba todo.
- La etiqueta `v1.0.0-aa1.2` la crea la IA. El prompt decía que lo haríamos nosotros, pero lo cambiamos después.
- La etiqueta se crea cuando este documento esté completo y la release probada en otra máquina Linux.

---

## Decisiones principales

### Cifrar los archivos de los incidentes

- **Contexto:** los archivos se guardaban sin cifrar en `storage/`. Pueden tener datos sensibles, como capturas de correos o informes, y cualquiera con acceso al disco podía leerlos.
- **Alternativas:** AES-256-GCM con Spring Security Crypto, Google Tink o solo un HMAC.
- **Criterio:** el HMAC detecta cambios, pero no oculta el contenido. Tink ayuda a cambiar de clave, pero es otra librería. Spring Security Crypto oculta el contenido, detecta cambios y ya la teníamos.
- **Verificación:** ciclo TDD con `FileEncryptionTest` y `EvidenceApiTest` ([red](evidencias/tdd/cifrado-archivos-red.txt), [green](evidencias/tdd/cifrado-archivos-green.txt)), PR #37.
- **Límite:** si roban también la clave del `.env`, los archivos se pueden leer. Si la clave se pierde, no se recuperan. Tampoco se detecta si alguien intercambia dos archivos cifrados.

### Nimbus en lugar de jjwt

- **Contexto:** en la AA1.1 y en el prompt del 18 de diciembre pedíamos jjwt, pero el login ya funcionaba con Nimbus.
- **Alternativas:** mantener Nimbus o cambiar a jjwt.
- **Criterio:** Nimbus viene con Spring Security y ya tenía pruebas. Con jjwt tendríamos dos librerías para lo mismo.
- **Verificación:** `AuthControllerTest` prueba el inicio y el cierre de sesión.
- **Límite:** un token robado sirve hasta que caduca, 15 minutos como máximo. Los tokens anulados al cerrar sesión se olvidan si se reinicia el servidor.

### Responder 403 a un incidente ajeno

- **Contexto:** la API respondía 404 cuando un empleado pedía el incidente de otro. En el prompt del 18 de diciembre pedimos que fuera un 403.
- **Alternativas:** 404, que no dice si el incidente existe, o 403, que dice que no hay permiso.
- **Criterio:** el 403 dice lo que pasa de verdad, y el intento queda en el registro interno como `ACCESS_DENIED`.
- **Verificación:** `IncidentApiTest.employeeCannotReadOthersIncident`.
- **Límite:** quien pruebe números puede saber qué incidentes existen, aunque no ve su contenido.

### Dos bases en un solo contenedor

- **Contexto:** el enunciado pide separar los datos de la aplicación y el registro interno.
- **Alternativas:** un contenedor para cada base, o uno con las dos y un usuario SQL para cada una.
- **Criterio:** un contenedor es más fácil de arrancar, y los permisos siguen separados: el usuario de la aplicación no entra en el registro, y el del registro solo puede añadir y leer.
- **Verificación:** `db/tests/comprobar-permisos.sh`, con 8 comprobaciones y 0 fallos.
- **Límite:** comparten servidor. Si cae, caen las dos, y su administrador puede entrar en ambas.

### Mantine para el diseño

- **Contexto:** la web funcionaba, pero con un diseño mínimo.
- **Alternativas:** Mantine, MUI, Ant Design y shadcn/ui. Las comparamos con capturas hechas con Claude en el navegador.
- **Criterio:** nos gustó cómo quedaba, y trae hechas piezas que necesitábamos: modo claro y oscuro, pasos del estado, historial y zona para arrastrar archivos.
- **Verificación:** recorrido en Chrome con los tres perfiles y otra vez la prueba de XSS ([capturas](evidencias/capturas/diseno-final/)), PR #40.
- **Límite:** son más dependencias que mantener, y en el móvil la tabla se desplaza de lado.

---

## Propuestas aceptadas, cambiadas y descartadas

| Propuesta | De quién | Qué hicimos | Por qué |
|---|---|---|---|
| Cifrar con Spring Security Crypto | IA | Aceptada | No añade librerías y detecta cambios |
| Google Tink o solo un HMAC | IA, como alternativas | Descartadas | Una librería más; el HMAC no oculta el contenido |
| Mantener Nimbus en lugar de jjwt | IA | Aceptada | Evita tener dos librerías de JWT |
| Responder 404 a un incidente ajeno | IA | Cambiada a 403 | Lo pedimos en el prompt, y el intento queda registrado |
| Hacer a mano la prueba de XSS | Equipo | Cambiada | La hizo la IA, con las capturas |
| Tarjetas de resumen que crecen con el cursor | Equipo | Cambiada | La IA propuso que además filtraran la lista, para que sirvieran de algo |
| Foto de perfil | Equipo | Descartada | Obligaba a cambiar la base de datos y validar otra subida justo antes de entregar |
| Buscador global y gráficos | IA (ejemplos del navegador) | Descartada | El enunciado no los pide |
| Documento aparte sobre el uso de la IA | IA | Descartada | Preferimos explicarlo aquí |

---

## Cómo hemos usado la IA

- **Herramientas:** Claude Code para el proyecto, y Claude en el navegador para recomendaciones sobre que librerias usar.
- **Nosotros:** escribimos los prompts, elegimos entre las opciones y pedimos cambios al ver el resultado.
- **Claude Code:** escribió el código, las pruebas y la documentación. También hizo los commits, las issues y las PR, porque se lo pedimos.
- **Conversaciones:** fragmentos de los chats en [conversaciones-con-la-ia.md](evidencias/conversaciones-con-la-ia.md), y una [captura de la comparación de librerías](evidencias/capturas/uso-de-la-ia/comparacion-de-librerias.png) en Claude del navegador.
