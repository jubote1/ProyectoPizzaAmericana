# Autogestión de pedidos

Pantalla `Autogestion.html` (menú Pedidos > Consulta de pedidos). Sirve para saber qué pasó con
un pedido **de hoy** cuando en la tienda no pueden comunicarse con el Contact Center. Es de solo
consulta: no cambia pedidos, ni plataformas, ni la tienda.

## Quién entra

| Rol | Qué tiendas ve |
|---|---|
| Administrador de Tienda | Todas |
| Líder de zona (Vivian, Dairon) | Todas |
| Superadministrador | Todas |

Decisión de operación (14-dic-2026): no se restringe a la tienda propia, porque la consulta es
urgente y un administrador puede estar reemplazando en otra. La tienda donde marcó ingreso hoy (o
la suya habitual) queda preseleccionada. El control es el permiso de la pantalla y la auditoría.

Se cambia en "Asignar pantallas a rol" y "Asignar rol a usuario". El servicio valida el permiso
por su cuenta, no basta con conocer la dirección.

## El gemelo en el POS de la tienda

La misma consulta está dentro del POS: en **Todas las transacciones** se selecciona el pedido y se
oprime **Autogestión** (`interfazGraficaPOS.VentPedAutogestion`). Para la tienda es el camino
corto, y así no tiene que entrar a la web.

El servlet es `/AutogestionPedidoPos`. No tiene sesión de navegador y por eso va como `INTERNO` en
`servicio_acceso`, pero **reusa `AutogestionCtrl` tal cual**: la tienda y el líder de zona ven la
misma respuesta, no dos cuentas distintas del mismo pedido. La tienda solo puede preguntar por su
propio número de pedido, que es el que tiene en pantalla.

Las grabaciones son la diferencia: en el POS piden la **huella de un administrador** (el mismo
`AutorizacionPOS.administrador()` de las demás autorizaciones) y **el audio nunca baja al
computador de la tienda**. El central resuelve el destinatario en `general.empleado.email` del
administrador que autorizó y se lo manda por correo; quien está en la tienda no escoge a quién le
llega. Queda auditado en `autogestion_consulta` con las acciones `PEDIDO-POS`, `LLAMAD-POS` y
`AUDIO-POS`.

Un administrador sin correo registrado no puede recibir grabaciones: la pantalla lo dice.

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
1b. Correr `sql/2026_12_15_02_autogestion_pos.sql` para el gemelo del POS.
2. Desplegar el WAR del central.
3. La pantalla ya funciona; falta solo la parte de llamadas.

### Grabaciones (central telefónica)

Qué se desarrolló para Issabel y cómo instalarlo paso a paso: `docs/AUTOGESTION_ISSABEL.html` (y su PDF).

El manual de usuario es `src/main/webapp/AyudaAutogestion.html` (se abre desde el botón Ayuda de la
pantalla); copia en `docs/MANUAL_AUTOGESTION_PEDIDOS.pdf`.

## Límites conocidos

- Solo pedidos de hoy.
- Los pedidos tomados en la tienda no están en el central: se muestra lo que tiene la tienda.
- Las llamadas se buscan por el teléfono del pedido; si el cliente llamó de otro número, no salen.
- Las llamadas a los números propios de cada tienda pasan por otra ruta y pueden no aparecer.
