-- Datos FICTICIOS de prueba. Contraseñas de demostración documentadas en el README.
-- Hashes BCrypt (coste 12) generados con: htpasswd -nbBC 12 x '<contraseña>'

INSERT INTO users (username, password_hash, full_name, role) VALUES
 ('empleado1', '$2y$12$HrD3LnMn0TS39Nh3qt0CJerqS/egisJHipilNm0f6zqeySrrpTx6m', 'Eva Empleada',   'EMPLOYEE'),
 ('empleado2', '$2y$12$YOASli89nT2NUFzwGD9StuZNwzJW84fi6m14vkLoYO3.HhXbGm0nC', 'Enric Empleado', 'EMPLOYEE'),
 ('analista1', '$2y$12$PxdPoEGp03EapBRkmLKY3unKVofrLQD5W8xRlxoM.U5horrtKURvi', 'Ana Analista',   'ANALYST'),
 ('admin1',    '$2y$12$iIy5hC0Th7Ub8mnuB1gdYOZEyU5VwUpVdM9S7YDIwzXC1zAA.2mG6', 'Adrià Admin',    'ADMIN');

INSERT INTO incidents (title, description, affected_asset, severity, status, reporter_id, assignee_id) VALUES
 ('Correo de phishing recibido',
  'He recibido un correo que suplanta al banco pidiendo mis credenciales.',
  'Correo corporativo', 'MEDIUM', 'REPORTED',
  (SELECT id FROM users WHERE username = 'empleado1'), NULL),
 ('Portátil extraviado',
  'He perdido el portátil de la empresa en el tren.',
  'Portátil PC-042', 'HIGH', 'IN_INVESTIGATION',
  (SELECT id FROM users WHERE username = 'empleado2'),
  (SELECT id FROM users WHERE username = 'analista1'));

INSERT INTO incident_status_history (incident_id, from_status, to_status, changed_by) VALUES
 (1, NULL, 'REPORTED', (SELECT id FROM users WHERE username = 'empleado1')),
 (2, NULL, 'REPORTED', (SELECT id FROM users WHERE username = 'empleado2')),
 (2, 'REPORTED', 'TRIAGED', (SELECT id FROM users WHERE username = 'analista1')),
 (2, 'TRIAGED', 'IN_INVESTIGATION', (SELECT id FROM users WHERE username = 'analista1'));

INSERT INTO comments (incident_id, author_id, body) VALUES
 (2, (SELECT id FROM users WHERE username = 'analista1'), 'Se ha bloqueado la cuenta y solicitado borrado remoto.');
