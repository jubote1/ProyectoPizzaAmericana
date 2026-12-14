#!/bin/bash
# Instala en la central Issabel la consulta de llamadas para Autogestion.
#
# Correr como root, desde la carpeta donde esta pa_llamadas.php:
#     bash instalar.sh                 instala y prueba
#     bash instalar.sh 3001234567      ademas muestra las llamadas de hoy de ese numero
#
# No toca Asterisk, ni Issabel, ni la base de datos, y no reinicia nada.
# Se puede correr varias veces: la clave que ya exista se conserva.

set -u

IP_CENTRAL="${IP_CENTRAL:-172.19.0.25}"
WEB="${PA_WEB:-/var/www/html/pa_llamadas}"
CONF="${PA_CONF:-/etc/pa_llamadas.conf}"
URL="${PA_URL:-https://127.0.0.1/pa_llamadas/index.php}"
HUELLA_ESPERADA="baeda0b4e227583acc8be2663bf93a75d59279bc4effc0cfeafcbe8d0d287d6c"
TELEFONO="${1:-3001234567}"
ORIGEN="$(cd "$(dirname "$0")" && pwd)/pa_llamadas.php"

decir()  { printf '\n== %s\n' "$1"; }
fallar() { printf '\nERROR: %s\n' "$1" >&2; exit 1; }

decir "1. Revisando la central (todavia no cambia nada)"
[ "$(id -u)" = "0" ] || fallar "Corralo como root."
[ -f "$ORIGEN" ] || fallar "No encuentro pa_llamadas.php junto a este script."
echo "$TELEFONO" | grep -qE '^[0-9]{10}$' || fallar "El telefono debe tener 10 digitos."
for c in php openssl curl sox; do
	command -v "$c" >/dev/null 2>&1 || fallar "Falta el programa $c."
done
php -v | head -1
USUARIO_WEB="$(ps -o user= -C httpd 2>/dev/null | tr -d ' ' | grep -v '^root$' | head -1)"
[ -n "$USUARIO_WEB" ] || USUARIO_WEB="asterisk"
GRUPO_WEB="$(id -gn "$USUARIO_WEB")" || fallar "No existe el usuario $USUARIO_WEB."
echo "Apache corre como $USUARIO_WEB (grupo $GRUPO_WEB)"
php -l "$ORIGEN" || fallar "El PHP tiene errores. No se instalo nada."

decir "2. Copiando el archivo"
mkdir -p "$WEB" || fallar "No pude crear $WEB."
cp "$ORIGEN" "$WEB/index.php" || fallar "No pude copiar el archivo."
chown -R "root:$GRUPO_WEB" "$WEB" || fallar "No pude cambiar el dueno de $WEB."
chmod 750 "$WEB"
chmod 640 "$WEB/index.php"
echo "Quedo en $WEB/index.php"

decir "3. Clave"
if [ -f "$CONF" ] && grep -qE '^token="[0-9a-f]{64}"' "$CONF"; then
	echo "Ya habia una clave: se conserva."
else
	TOKEN="$(openssl rand -hex 32)" || fallar "No pude generar la clave."
	( umask 027; printf 'token="%s"\nip_permitida="%s"\n' "$TOKEN" "$IP_CENTRAL" > "$CONF" ) || fallar "No pude escribir $CONF."
	unset TOKEN
	echo "Clave nueva creada."
fi

dejar_configuracion() {
	sed -i "s/^ip_permitida=.*/ip_permitida=\"$1\"/" "$CONF"
	chown "root:$GRUPO_WEB" "$CONF"
	chmod 640 "$CONF"
}
dejar_configuracion "$IP_CENTRAL"

decir "4. Probando"
CODIGO="$(curl -sk -o /dev/null -w '%{http_code}' "$URL")"
[ "$CODIGO" = "403" ] || fallar "Sin clave debia responder 403 y respondio $CODIGO. (503: no lee $CONF; 404: no encuentra el archivo)"
echo "Sin clave rechaza: correcto."

# Para probar aqui mismo se permite 127.0.0.1 un momento; al salir se quita, pase lo que pase.
trap 'dejar_configuracion "$IP_CENTRAL"' EXIT
dejar_configuracion "$IP_CENTRAL,127.0.0.1"
CLAVE="$(sed -n 's/^token="\(.*\)"$/\1/p' "$CONF")"
# La clave va por la entrada de curl para que no se vea en la lista de procesos.
RESPUESTA="$(printf 'header = "X-PA-Token: %s"\n' "$CLAVE" | curl -sk -K - "$URL?accion=listar&telefono=$TELEFONO&fecha=$(date +%F)")"
unset CLAVE
dejar_configuracion "$IP_CENTRAL"
trap - EXIT
echo "Respuesta: $RESPUESTA"
case "$RESPUESTA" in
	*'"registro":true'*)  echo "Lee el registro de llamadas: correcto." ;;
	*'"registro":false'*) fallar "Responde, pero no pudo leer la base de llamadas (revise /etc/amportal.conf)." ;;
	*)                    fallar "La respuesta no es la esperada." ;;
esac

decir "5. Certificado"
HUELLA="$(openssl s_client -connect 127.0.0.1:443 </dev/null 2>/dev/null \
	| openssl x509 -noout -fingerprint -sha256 2>/dev/null | sed 's/.*=//' | tr -d ':' | tr 'A-F' 'a-f')"
if [ -z "$HUELLA" ]; then
	echo "No pude leer el certificado; las llamadas pueden fallar. Avise a Sistemas."
elif [ "$HUELLA" = "$HUELLA_ESPERADA" ]; then
	echo "La huella coincide con la que ya esta en el sistema central."
else
	echo "OJO: la huella es distinta. En el central, parametro CENTRALTELEFONICAHUELLA, ponga:"
	echo "$HUELLA"
fi

decir "LISTO. Falta un paso, en el sistema central"
echo "1) Vea la clave:      cat $CONF"
echo "2) En HeidiSQL, contra el servidor central, ejecute poniendo la clave:"
echo "   UPDATE general.parametros SET valortexto = 'LA_CLAVE' WHERE valorparametro = 'CENTRALTELEFONICATOKEN';"
echo "La clave no se envia por chat ni por correo."
