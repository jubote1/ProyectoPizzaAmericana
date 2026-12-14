#!/bin/bash
# Quita de la central Issabel la consulta de llamadas de Autogestion.
# Correr como root:  bash desinstalar.sh
# No toca Asterisk, ni Issabel, ni las grabaciones.

set -u
WEB="${PA_WEB:-/var/www/html/pa_llamadas}"
CONF="${PA_CONF:-/etc/pa_llamadas.conf}"

[ "$(id -u)" = "0" ] || { echo "Corralo como root." >&2; exit 1; }
rm -f "$WEB/index.php" "$CONF"
[ -d "$WEB" ] && rmdir "$WEB"
echo "Quitado. En el sistema central deje vacio el parametro CENTRALTELEFONICATOKEN."
