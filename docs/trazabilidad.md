# Trazabilidad: AA1.1 → DFD → STRIDE → control → prueba → evidencia

Las tres amenazas prioritarias de la AA1.1: E2 y E3 tienen riesgo 9, y E8 es la que bloquea el acceso a las funciones de administración (riesgo 6, pero condiciona R01).

| | E8 · Elevation of Privilege | E2 · Tampering / IDOR | E3 · XSS almacenado |
|---|---|---|---|
| **Requisito AA1.1** | R01 (perfiles), R07 (registro) | R02, R03 | R03 (texto libre), R05 |
| **Flujo DFD** | 2.3 Verificar token y rol, F2.A5, F2.A7, TB1 | F1.5, P3 | F1.5, F1.6, D2 |
| **Amenaza** | Un empleado llama directamente a los endpoints de administración | Un empleado cambia el id en la URL y lee incidentes ajenos | Un comentario con `<script>` se ejecuta en el navegador del analista |
| **Requisito de seguridad** | Todas las operaciones de administración se autorizan por rol **en el servidor**, y la denegación queda registrada | La API comprueba en cada operación que el usuario es el propietario o tiene el rol | El texto de usuario nunca se interpreta como HTML |
| **Control** | `SecurityConfig`: `/api/admin/** → hasRole(ADMIN)` + `@PreAuthorize` en `AdminController` + `ACCESS_DENIED` en la base interna | Consulta filtrada por `reporter_id` del token; un incidente ajeno da 404 | React escapa el texto (sin `dangerouslySetInnerHTML`) + cabecera CSP `default-src 'none'` en la API + validación de longitud |
| **Prueba** | `AdminAccessTest` (TDD ciclo 1) | `IncidentApiTest` (issue #1): `employeeCannotReadOthersIncident`, `listingDependsOnProfile` | Test de componente o manual con un comentario `<img src=x onerror=alert(1)>` (issue #2) |
| **Evidencia** | [ciclo1-red](evidencias/tdd/ciclo1-red.txt) → [green](evidencias/tdd/ciclo1-green.txt) → [refactor](evidencias/tdd/ciclo1-refactor.txt); [e2e](evidencias/hito-11dic-e2e.txt) | [incidentes-red](evidencias/tdd/incidentes-red.txt) → [green](evidencias/tdd/incidentes-green.txt); [e2e 18 dic](evidencias/hito-18dic-e2e.txt) (404 en el IDOR) | Test `comments` de `IncidentApiTest`: la API guarda el texto literal; falta la prueba en el navegador |
| **Estado** | Hecho | Hecho (Sergi, pendiente de merge) | Control hecho; falta la prueba de interfaz (issue #2) |

## Cambio en el DFD (pendiente, issue #3)

R07 separa los datos: en el DFD1 se añade el almacén **D4 · Registro interno (base `incidenthub_audit`)**, al otro lado de TB2, con flujos de solo escritura desde P2 (logins), P3 (cambios de estado) y P4 (descargas), y un flujo de lectura hacia el administrador. El resto de diagramas no cambia.
