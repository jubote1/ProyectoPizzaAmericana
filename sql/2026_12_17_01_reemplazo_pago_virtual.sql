-- Trazabilidad 1:1 de pedidos con Pago Virtual heredado de otro pedido ya pagado
-- (por ejemplo, pedido pagado por Wompi enviado a una tienda equivocada y recreado en la tienda correcta).
-- Aplicable en base de datos central: pizzaamericana.

CREATE TABLE IF NOT EXISTS pizzaamericana.pedido_reemplazo_pago_virtual (
  id BIGINT NOT NULL AUTO_INCREMENT,
  idpedido_nuevo INT NOT NULL,
  idtienda_nueva INT NOT NULL DEFAULT 0,
  idpedido_origen INT NOT NULL,
  idtienda_origen INT NOT NULL DEFAULT 0,
  idlink_origen VARCHAR(50) NOT NULL DEFAULT '',
  valor_origen DOUBLE NOT NULL DEFAULT 0,
  valor_nuevo DOUBLE NOT NULL DEFAULT 0,
  motivo VARCHAR(150) NOT NULL DEFAULT '',
  usuario VARCHAR(50) NOT NULL DEFAULT '',
  fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_reemplazo_pedido_nuevo (idpedido_nuevo),
  UNIQUE KEY uq_reemplazo_pedido_origen (idpedido_origen),
  KEY idx_reemplazo_fecha (fecha_hora)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COMMENT='Trazabilidad de pedidos con pago virtual heredado de otro pedido ya pagado.';
