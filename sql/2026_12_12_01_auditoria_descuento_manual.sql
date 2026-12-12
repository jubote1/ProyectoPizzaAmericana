-- Auditoria del descuento manual del tomador de pedidos nuevo (TomaPedidosPOS).
--
-- POR QUE
-- El descuento manual NO existe en el tomador actual (Pedidos.html): es funcionalidad
-- nueva del motor. Hoy se aplica asi:
--   - la pantalla lo esconde a quien no sea lider o administrador (tomapedidospos.js),
--   - el servidor NO mira el rol, NO pone tope y NO guarda el motivo.
-- O sea: el unico control vive en el navegador, y el motivo que escribe el asesor se
-- pierde. Lo unico que queda en la base es `pedido.descuento`, sin quien ni por que.
--
-- Para el domicilio exonerado si hay auditoria (auditoria_domicilio_exonerado) y esta
-- tabla es su gemela, con la misma forma, para que un descuento de plata directa quede
-- con el mismo rastro.
--
-- Se puede correr varias veces sin danar nada.

CREATE TABLE IF NOT EXISTS pizzaamericana.auditoria_descuento_manual (
  idauditoria     INT          NOT NULL AUTO_INCREMENT,
  idpedido        INT          NOT NULL,
  idtienda        INT          NOT NULL,
  usuario         VARCHAR(50)  NOT NULL,
  motivo          VARCHAR(100) NOT NULL,
  valor_descuento DOUBLE       NOT NULL DEFAULT 0,
  total_pedido    DOUBLE       NOT NULL DEFAULT 0,
  fecha_hora      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idauditoria),
  KEY idx_adm_pedido (idpedido),
  KEY idx_adm_fecha (fecha_hora)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;
