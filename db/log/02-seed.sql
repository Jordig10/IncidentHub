-- Datos FICTICIOS de la base interna: eventos de ejemplo con el formato de docs/bases-de-datos.md.
-- Ningún evento contiene contraseñas, tokens ni cuerpos de petición.
-- Los actor_id corresponden a las cuentas de db/app/02-seed.sql (1 empleado1, 2 empleado2, 3 analista1, 4 admin1).

INSERT INTO audit_event (occurred_at, action, outcome, request_id, actor_id, resource_type, resource_id, detail, source_ip) VALUES
 ('2026-12-01 09:00:00+00', 'LOGIN',                  'SUCCESS', '00000000-0000-4000-8000-000000000001', 2, 'USER',     '2', NULL,                       '127.0.0.1'),
 ('2026-12-01 09:05:00+00', 'INCIDENT_CREATE',        'SUCCESS', '00000000-0000-4000-8000-000000000002', 2, 'INCIDENT', '2', NULL,                       '127.0.0.1'),
 ('2026-12-01 10:00:00+00', 'LOGIN',                  'FAILURE', '00000000-0000-4000-8000-000000000003', 3, 'USER',     '3', 'bad_credentials',          '127.0.0.1'),
 ('2026-12-01 10:01:00+00', 'LOGIN',                  'SUCCESS', '00000000-0000-4000-8000-000000000004', 3, 'USER',     '3', NULL,                       '127.0.0.1'),
 ('2026-12-01 10:10:00+00', 'INCIDENT_STATUS_CHANGE', 'SUCCESS', '00000000-0000-4000-8000-000000000005', 3, 'INCIDENT', '2', 'REPORTED->TRIAGED',        '127.0.0.1'),
 ('2026-12-01 10:20:00+00', 'INCIDENT_STATUS_CHANGE', 'SUCCESS', '00000000-0000-4000-8000-000000000006', 3, 'INCIDENT', '2', 'TRIAGED->IN_INVESTIGATION', '127.0.0.1');
