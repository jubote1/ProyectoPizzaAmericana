-- ---------------------------------------------------------------------------
-- 2026-12-15  Autogestion del pedido desde el POS de la tienda
--
-- La pantalla de Autogestion que usan los lideres de zona (/AutogestionPedidos,
-- con sesion de navegador) ahora tiene un gemelo que consume el POS:
-- /AutogestionPedidoPos. Es el MISMO controlador y por lo tanto la misma
-- respuesta; lo unico que cambia es como se identifica quien pregunta.
--
-- Este script solo clasifica el servicio nuevo. No crea tablas ni parametros:
-- usa autogestion_consulta y los parametros CENTRALTELEFONICA* que dejo
-- 2026_12_14_01_autogestion_pedidos.sql, que debe correr antes.
--
-- Por que INTERNO y no SESION: lo llama el POS de la tienda por HTTP, sin
-- navegador y sin sesion. La autorizacion la hace el servlet: las grabaciones
-- exigen un empleado administrador y activo en general.empleado, y el audio
-- NO baja al POS, se envia al correo de ese administrador.
--
-- Idempotente: se puede correr varias veces.
-- ---------------------------------------------------------------------------

USE pizzaamericana;

INSERT IGNORE INTO servicio_acceso (patron_url, clase, modo, riesgo, nota)
VALUES ('/AutogestionPedidoPos', 'INTERNO', 'LOG', 'alto',
        'Autogestion del pedido desde el POS. Datos del cliente y grabaciones; el servlet exige administrador para las llamadas.');

-- PARA DEVOLVERLO
--   DELETE FROM pizzaamericana.servicio_acceso WHERE patron_url = '/AutogestionPedidoPos';
