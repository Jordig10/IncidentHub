#!/bin/sh
# Inicialización de las dos bases de datos de IncidentHub.
# Lo ejecuta la imagen oficial de PostgreSQL la PRIMERA vez que arranca el volumen.
# Para reinicializar:  docker compose down -v && docker compose up -d
set -eu

# Ruta fija: el entrypoint puede "sourcear" el script y entonces $0 no es fiable.
DIR=/docker-entrypoint-initdb.d
PSQL="psql -v ON_ERROR_STOP=1 --username $POSTGRES_USER"

echo "[init] Creando roles y bases de datos"
$PSQL --dbname postgres \
  -v app_pw="$APP_DB_PASSWORD" \
  -v audit_pw="$AUDIT_DB_PASSWORD" <<'SQL'
CREATE ROLE ih_app   LOGIN PASSWORD :'app_pw';
CREATE ROLE ih_audit LOGIN PASSWORD :'audit_pw';

CREATE DATABASE incidenthub_app;
CREATE DATABASE incidenthub_audit;

-- Nadie se conecta por defecto; cada usuario solo a su base.
REVOKE ALL ON DATABASE incidenthub_app   FROM PUBLIC;
REVOKE ALL ON DATABASE incidenthub_audit FROM PUBLIC;
GRANT CONNECT ON DATABASE incidenthub_app   TO ih_app;
GRANT CONNECT ON DATABASE incidenthub_audit TO ih_audit;
SQL

echo "[init] Esquema de la base de la aplicación"
$PSQL --dbname incidenthub_app -f "$DIR/app/01-schema.sql"
echo "[init] Datos ficticios de la aplicación"
$PSQL --dbname incidenthub_app -f "$DIR/app/02-seed.sql"

echo "[init] Esquema de la base interna (auditoría)"
$PSQL --dbname incidenthub_audit -f "$DIR/log/01-schema.sql"
echo "[init] Datos ficticios de la base interna"
$PSQL --dbname incidenthub_audit -f "$DIR/log/02-seed.sql"

echo "[init] Listo"
