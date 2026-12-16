#!/bin/sh
# Prueba de R07: separación de las dos bases y mínimo privilegio de cada usuario SQL.
# Uso (desde la raíz del repo, con la base arrancada):  sh db/tests/verify-permissions.sh
# Resultado esperado: todas las líneas en OK y código de salida 0.
set -u
cd "$(dirname "$0")/../.."
set -a; . ./.env; set +a

FAILS=0
run() { # usuario base password sql
  docker exec -e PGPASSWORD="$3" incidenthub-db \
    psql -h localhost -U "$1" -d "$2" -tAc "$4" >/dev/null 2>&1
}
expect_ok()   { if run "$@";   then echo "OK   (permitido) $5"; else echo "FAIL (debería permitirse) $5"; FAILS=$((FAILS+1)); fi; }
expect_deny() { if run "$@";   then echo "FAIL (debería denegarse) $5"; FAILS=$((FAILS+1)); else echo "OK   (denegado)  $5"; fi; }

A="$APP_DB_PASSWORD"; U="$AUDIT_DB_PASSWORD"
expect_ok   ih_app   incidenthub_app   "$A" "SELECT count(*) FROM users"                 "ih_app lee usuarios de su base"
expect_deny ih_app   incidenthub_audit "$A" "SELECT 1"                                   "ih_app NO puede conectarse a la base interna"
expect_deny ih_app   incidenthub_app   "$A" "CREATE TABLE x(id int)"                     "ih_app NO puede crear tablas (sin DDL)"
expect_deny ih_app   incidenthub_app   "$A" "DELETE FROM incident_status_history"        "ih_app NO puede borrar el historial"
expect_deny ih_audit incidenthub_app   "$U" "SELECT 1"                                   "ih_audit NO puede conectarse a la base de la app"
expect_ok   ih_audit incidenthub_audit "$U" "SELECT count(*) FROM audit_event"           "ih_audit lee el registro"
expect_deny ih_audit incidenthub_audit "$U" "UPDATE audit_event SET detail='x'"          "ih_audit NO puede modificar eventos"
expect_deny ih_audit incidenthub_audit "$U" "DELETE FROM audit_event"                    "ih_audit NO puede borrar eventos"

echo "Fallos: $FAILS"
exit $FAILS
