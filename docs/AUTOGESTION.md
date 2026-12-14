# Autogestión de pedidos

Pantalla `Autogestion.html` (menú Pedidos > Consulta de pedidos). Sirve para saber qué pasó con
un pedido **de hoy** cuando en la tienda no pueden comunicarse con el Contact Center. Es de solo
consulta: no cambia pedidos, ni plataformas, ni la tienda.

## Quién entra

| Rol | Qué tiendas ve |
|---|---|
| Administrador de Tienda | La suya (la de los reportes) y la que tenga marcada en el ingreso de hoy |
| Supervisor de Zona (Vivian, Dairon) | Todas |
| Superadministrador | Todas |

Se cambia en "Asignar pantallas a rol" y "Asignar rol a usuario". El servicio valida el permiso
por su cuenta, no basta con conocer la dirección.

## De dónde sale cada cosa

| En pantalla | Fuente |
|---|---|
| Pedido registrado | central `pedido` por `(idtienda, numposheader, hoy)` |
| Estado de cocina y domicilio | base de la tienda: `pedido`, `cambios_estado_pedido` |
| Cómo llegó (DiDi, Rappi, tienda virtual, bot) | `log_pedido_didi`, `log_pedido_rappi`, `log_pedido_virtual_kuno`, `log_pedido_crmbot` |
| Cómo va en DiDi o Rappi | consulta en vivo, solo lectura, con los tokens de `integracion_crm` |
| Llamadas y grabaciones | central Issabel, script `scripts_servidor/issabel/pa_llamadas.php` |
| Quién consultó y escuchó | `pizzaamericana.autogestion_consulta` |

No se muestran comisiones ni valores de contrato con las plataformas.

## Puesta en marcha

1. Correr `sql/2026_12_14_01_autogestion_pedidos.sql` en el central.
2. Desplegar el WAR del central.
3. La pantalla ya funciona; falta solo la parte de llamadas.

### Grabaciones (en la central telefónica 172.19.0.180, como root)

No cambia la configuración de Asterisk ni de Issabel: agrega una carpeta web y un archivo de
configuración.

1. Copiar `scripts_servidor/issabel/pa_llamadas.php` a `/var/www/html/pa_llamadas/index.php`.
2. Crear la clave y el archivo de configuración (la clave no se pega en chats ni correos):

   ```bash
   printf 'token="%s"\nip_permitida="172.19.0.25"\n' "$(openssl rand -hex 32)" > /etc/pa_llamadas.conf
   chown root:asterisk /etc/pa_llamadas.conf
   chmod 640 /etc/pa_llamadas.conf
   ```

3. Poner esa misma clave en el central:

   ```sql
   UPDATE general.parametros SET valortexto = '<clave>' WHERE valorparametro = 'CENTRALTELEFONICATOKEN';
   ```

4. Comprobar desde el servidor central que sin clave no entrega nada (debe responder 403):

   ```bash
   curl -sk -o /dev/null -w '%{http_code}\n' https://172.19.0.180/pa_llamadas/index.php
   ```

Si el usuario de Apache de la central no es `asterisk` (`ps -o user= -C httpd | sort -u`), usar ese
grupo en el `chown`.

El central no apaga la verificación del certificado: **fija** el de la central por su huella
(`CENTRALTELEFONICAHUELLA`). Si algún día se regenera (el actual vence el 2027-05-01), hay que
actualizar la huella:

```bash
openssl x509 -in <certificado> -noout -fingerprint -sha256
```

## Límites conocidos

- Solo pedidos de hoy.
- Los pedidos tomados en la tienda no están en el central: se muestra lo que tiene la tienda.
- Las llamadas se buscan por el teléfono del pedido; si el cliente llamó de otro número, no salen.
- Las llamadas a los números propios de cada tienda pasan por otra ruta y pueden no aparecer.
