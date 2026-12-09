-- ============================================================================
-- Reorganizacion de menus Toma/Consulta de Pedidos Nuevo Motor y ocultamiento
-- de PedidosClasico.html (Registro Pedido - Clasico).
-- Idempotente. Ejecutar en central (pizzaamericana).
-- ============================================================================

-- 1. Ocultar "Nuevo Pedido - Clasico" (PedidosClasico.html) para todos los roles
UPDATE pizzaamericana.pantalla
   SET activo = 'N'
 WHERE url_html = 'PedidosClasico.html';

DELETE rp
  FROM pizzaamericana.rol_pantalla rp
  JOIN pizzaamericana.pantalla p ON rp.idpantalla = p.idpantalla
 WHERE p.url_html = 'PedidosClasico.html';

-- 2. Asegurar "Nuevo Pedido (Nuevo Motor POS)" debajo de "Nuevo Pedido" (orden 10 -> 15)
UPDATE pizzaamericana.pantalla
   SET idmodulo = 13,
       orden    = 15,
       activo   = 'S'
 WHERE url_html = 'TomaPedidosPOS.html';

-- 3. Renombrar y ubicar "Consulta Pedidos Nuevo Motor" debajo de "Consulta Pedidos Registrados" (orden 10 -> 15)
UPDATE pizzaamericana.pantalla
   SET nombre   = 'Consulta Pedidos Nuevo Motor',
       idmodulo = 14,
       orden    = 15,
       activo   = 'S'
 WHERE url_html = 'ConsultaPedidosNuevoMotor.html';

-- 4. Asignar ambas pantallas del Nuevo Motor a todos los roles que tengan "Nuevo Pedido" (Pedidos.html)
INSERT IGNORE INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
SELECT rp_base.idrol, p_dest.idpantalla
  FROM pizzaamericana.rol_pantalla rp_base
  JOIN pizzaamericana.pantalla p_base ON rp_base.idpantalla = p_base.idpantalla
  JOIN pizzaamericana.pantalla p_dest ON p_dest.url_html IN ('TomaPedidosPOS.html', 'ConsultaPedidosNuevoMotor.html')
 WHERE p_base.url_html = 'Pedidos.html';
