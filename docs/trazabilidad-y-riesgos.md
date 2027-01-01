# Trazabilidad con la AA1.1, estado de los hitos y riesgos

## Requisitos que cubre el MVP

Se mantienen los identificadores R01–R07 de la AA1.1. R07 se divide en la base de la aplicación y la base interna de registro; el antiguo R08 (auditoría) pasa a formar parte de R07.

| Req. | Qué cubre el MVP | Estado (31 dic) | Issue |
|---|---|---|---|
| R01 | Login y logout locales con usuario y contraseña, tres perfiles, y alta de usuarios y cambio de rol por el administrador | Hecho | #5, #12 |
| R02 | Incidente vinculado al reportante y al analista asignado; estados con reapertura validados en el servidor | Hecho | #1 |
| R03 | Consulta según el perfil y comentarios de texto | Hecho | #1, #2 |
| R04 | Subir y descargar un fichero vinculado al incidente, solo por la API y con permiso | Hecho: subir y descargar, en la API y en la web, y cifrados en el disco. Borrar archivos queda fuera de esta versión | #22, #24, #34 |
| R05 | SPA React separada en modelo (`src/api`), vistas (`src/components`) y controlador (`App`) | Hecho. Diseño con Mantine, en modo claro y oscuro: [capturas](evidencias/capturas/diseno-final/) | #6, #2, #39 |
| R06 | API REST con contrato documentado en [contrato-api.md](contrato-api.md) | Hecho | #5, #1 |
| R07 | Dos bases separadas con usuarios SQL de mínimo privilegio ([bases-de-datos.md](bases-de-datos.md)) | Hecho | #4, #11 |

## Tres amenazas prioritarias

| | E8 · Elevación de privilegios | E2 · IDOR (incidente ajeno) | E3 · XSS almacenado |
|---|---|---|---|
| **Requisito AA1.1** | R01, R07 | R02, R03 | R03, R05 |
| **Flujo DFD** | 2.3 Verificar token y rol, F2.A5, F2.A7, TB1 | F1.5, P3 | F1.5, F1.6, D2 |
| **Amenaza (STRIDE)** | Un empleado o analista llama directamente a la API de administración | Un empleado cambia el id de la URL para leer o comentar incidentes ajenos; un analista cambia el estado de un incidente que no es suyo | Un comentario con HTML o `<script>` se ejecuta en el navegador del analista |
| **Requisito de seguridad** | La gestión de cuentas y del registro solo la hace ADMIN, comprobado en el servidor, y cada denegación queda registrada | En cada operación la API comprueba el permiso sobre el incidente concreto | El texto del usuario nunca se interpreta como HTML |
| **Control** | Regla `/api/admin/** → hasRole(ADMIN)` más `@PreAuthorize` en `AdminController`; `ACCESS_DENIED` en `incidenthub_log`; el admin no puede cambiar su propio rol | `IncidentPolicy`: un empleado solo accede a sus incidentes y solo el analista asignado cambia el estado (403 + `ACCESS_DENIED`) | React escapa el texto (sin `dangerouslySetInnerHTML`), cabecera CSP `default-src 'none'` en la API y límite de longitud |
| **Prueba** | `AdminAccessTest`, `AdminUserManagementTest` | `IncidentApiTest`: `employeeCannotReadOthersIncident`, `analystMustBeAssignee`, `comments` | `IncidentApiTest.comments`: la API guarda `<img src=x onerror=alert(1)>` como texto literal. En el navegador (31 dic, Chrome 159, Windows 11): empleado1 lo escribe en un comentario y analista1 lo abre; se lee como texto y no se ejecuta |
| **Evidencia** | TDD: [red](evidencias/tdd/solo-admin-1-red.txt) → [green](evidencias/tdd/solo-admin-1-green.txt) → [refactor](evidencias/tdd/solo-admin-1-refactor.txt); ampliación: [red](evidencias/tdd/alta-usuarios-1-red.txt) → [green](evidencias/tdd/alta-usuarios-1-green.txt) → [refactor](evidencias/tdd/alta-usuarios-1-refactor.txt) | TDD: [red](evidencias/tdd/permisos-incidente-1-red.txt) → [green](evidencias/tdd/permisos-incidente-1-green.txt) → [refactor](evidencias/tdd/permisos-incidente-1-refactor.txt); [captura 05](evidencias/capturas/hito-18dic/05-empleado2-solo-los-suyos.png): empleado2 no ve el incidente de empleado1 | [Captura](evidencias/capturas/prueba-xss/comentario-se-ve-como-texto.png): analista1 ve el comentario como texto |

## Control criptográfico

| | |
|---|---|
| **Qué protege** | Los archivos de los incidentes guardados en el disco (almacén D3, flujos F2.C3 y F2.C8) |
| **Propiedad** | Confidencialidad, y detectar si alguien los ha cambiado |
| **Control** | AES-256-GCM con Spring Security Crypto, en `FileStorage`. La clave está en el `.env` y es distinta de la del JWT |
| **Prueba** | `FileEncryptionTest` y `EvidenceApiTest`: `encryptedFileIsDownloadedAsOriginal`, `modifiedFileIsNotDownloaded` |
| **Evidencia** | TDD: [red](evidencias/tdd/cifrado-archivos-red.txt) → [green](evidencias/tdd/cifrado-archivos-green.txt). No hizo falta refactor |
| **Límite** | No protege si alguien consigue también la clave. Si la clave se pierde, los archivos no se pueden recuperar |

## Cambio en el DFD

R07 separa los datos, así que el DFD tiene un almacén nuevo: **D4 · Registro interno (base `incidenthub_log`)**, al otro lado de TB2. Aparece en los niveles 1 y 2, con los flujos que escriben en él y la lectura del administrador. También indica que los ficheros se guardan cifrados. Fichero editable: [dfd/Grup2_IncidentHub_DFD.drawio](dfd/Grup2_IncidentHub_DFD.drawio) (issue #3, PR #38).

## Estado de los hitos

| Fecha | Qué pide el enunciado | Estado | Evidencia |
|---|---|---|---|
| 11 dic | Dos bases, formato de logs y una pantalla React que lee un dato de la base por la API | Hecho el 16 dic | [permisos-bases-de-datos.txt](evidencias/permisos-bases-de-datos.txt), [recorrido-11dic.txt](evidencias/recorrido-11dic.txt), [bases-de-datos.md](bases-de-datos.md) |
| 18 dic | Recorridos con los tres perfiles, permisos en el servidor y primer ciclo TDD | Hecho el 17 dic | [capturas](evidencias/capturas/hito-18dic/), [tdd/](evidencias/tdd/) |
| 19–23 dic | Fichero adjunto (R04), operación registrada y elección del control criptográfico | Hecho el 22 dic, con el recorrido completo de los tres perfiles. Control elegido: cifrar los archivos guardados con AES-256-GCM (Spring Security Crypto) | [pruebas](evidencias/tdd/archivos-incidente-green.txt), [capturas](evidencias/capturas/hito-23dic/) |
| 24–30 dic | Control criptográfico, segundo ciclo TDD, pruebas y documentación | Cifrado, segundo ciclo TDD, prueba de XSS, DFD y diseño de la web hechos el 31 dic | [tdd/](evidencias/tdd/), [captura XSS](evidencias/capturas/prueba-xss/comentario-se-ve-como-texto.png), [diseño final](evidencias/capturas/diseno-final/) |
| 30 dic | Rama release, build en `build/` y tag `v1.0.0-aa1.2`, verificada desde un clon limpio en Linux | Hecho el 1 ene. La build arranca y pasan las 63 pruebas en una máquina virtual con Kali (commit `0c366f6`). Después solo cambió la documentación. Sergi también la ha probado y funciona, sin guardar la salida | [prueba-kali.txt](evidencias/prueba-kali.txt), [captura](evidencias/capturas/prueba-kali/build-arrancada.png) |

## Reparto del 24 al 30 de diciembre

| Integrante | Tareas |
|---|---|
| Sergi | Cifrado de los archivos con el segundo ciclo TDD |
| Jordi | Prueba de XSS en el navegador, diseño de la web con Mantine, DFD (issue #3, al principio era de Sergi), cambios de nombre de ficheros, documentación final, prueba en otra máquina Linux (al principio era de Sergi) y release |

## Desviaciones y riesgos

| Tipo | Descripción | Tratamiento |
|---|---|---|
| Desviación | El hito del 11 dic se completó el 16 dic | Recuperado antes del hito del 18 |
| Desviación | El cifrado, la prueba de XSS y el DFD se terminaron el 31 dic, un día tarde, y la release del 30 dic se cerró el 1 ene | Terminado antes de la entrega del 4 de enero |
| Desviación | Los JWT se firman con Nimbus (incluido en Spring Security) y no con jjwt, como decía la AA1.1 | Decisión del equipo en [decisions.md](decisions.md) |
| Desviación | Sin refresh token: solo un access token de 15 min | Aceptado: hay que volver a entrar cuando caduca |
| Riesgo aceptado | Un cambio de rol no afecta al token que ya tiene el usuario; se aplica en su siguiente login | Como máximo 15 min, lo que dura el token |
| Riesgo aceptado | Responder 403 a un incidente ajeno revela que ese id existe | Decisión del equipo en [decisions.md](decisions.md); los ids no dan más información y el acceso queda registrado |
| Riesgo aceptado | La lista de tokens revocados vive en memoria y se pierde al reiniciar | Aceptable en local con una sola instancia; el token caduca en 15 min igualmente |
| Riesgo aceptado | Si la base interna falla, la petición continúa y el error solo queda en el log del servidor | Prioriza la disponibilidad; revisar en la AA1.3 |
| Riesgo pendiente | El tipo de archivo se decide por sus primeros bytes: no detecta un PDF malicioso y no hay antivirus | Los archivos siempre se descargan, nunca se abren en el navegador |
| Riesgo aceptado | No se pueden borrar archivos: uno subido por error se queda en el incidente | Fuera de esta versión |
| Riesgo pendiente | No hay pruebas automáticas de la web en el repositorio | El recorrido se comprueba en el navegador y se guarda en capturas |
| Riesgo aceptado | En el móvil, la tabla de incidentes se desplaza de lado | La aplicación se usa sobre todo en el ordenador |
| Riesgo pendiente | Sin HTTPS en local | El despliegue con proxy HTTPS queda para la AA1.3 |
| Riesgo pendiente | Sin límite de intentos en el login (fuerza bruta) | Pendiente de decidir |
| Riesgo aceptado | Los archivos subidos antes del cifrado no se pueden descargar | Solo había archivos de prueba en local |
| Riesgo pendiente | Si alguien con acceso al disco intercambia dos archivos cifrados, no se detecta: el `sha256` se guarda, pero no se compara al descargar | Pendiente de decidir |
