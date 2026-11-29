-- ============================================================================
-- BITACORA DE REENVIOS DE PEDIDO, CON LA EXPLICACION DEL ASESOR
-- 2026-11-29
--
-- POR QUE
--
-- Hoy un reenvio no deja rastro: `pedido.usuarioreenvio` es UNA columna que se
-- sobrescribe con el ultimo que reenvio. Si un pedido se reenvia tres veces solo
-- queda el nombre del ultimo, y no se sabe cuantas veces fue, cuando, ni si fue
-- a la tienda. `stringpixel` se sobrescribe igual.
--
-- Y lo unico que avisaba era un correo a jubote1@gmail.com, quemado en
-- `PedidoDAO.finalizarPedidoReenvioPOSPM`, que disparaba en el 93,6% de los
-- reenvios (486 de 519 entre el 1-sep y el 28-nov): no distingue nada, asi que
-- nadie lo mira.
--
-- LO QUE SI HAY DEBAJO, medido el 2026-11-29 sobre esos mismos tres meses:
-- 112 pedidos de pago virtual se reenviaron A LA TIENDA sin tener pago
-- ($7.211.430), y de esos **109 no tienen un solo evento en log_evento_wompi**
-- ($7.043.680). En la tienda se cerraron como PAG-VIRTUAL, o sea contados como
-- cobrados. Si esa plata se recogio de otra forma en la puerta o no se recogio,
-- el central no lo puede saber: por eso se le pregunta al asesor.
--
-- Decision de Juan David (29-nov): la explicacion es TEXTO LIBRE, y si no la
-- escribe NO se permite el envio.
--
-- Idempotente.
-- ============================================================================

USE pizzaamericana;

CREATE TABLE IF NOT EXISTS pedido_reenvio (
  id                BIGINT NOT NULL AUTO_INCREMENT,
  idpedido          INT NOT NULL,
  idtienda          INT NOT NULL DEFAULT 0,
  fecha_hora        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  usuario           VARCHAR(50) NOT NULL DEFAULT '',
  envio_tienda      CHAR(1) NOT NULL DEFAULT 'N',
  -- Como estaba el pedido EN EL MOMENTO del reenvio. Se guarda aqui y no se
  -- recalcula despues porque el pago puede llegar mas tarde, y entonces ya no
  -- se sabria si el asesor reenvio algo impago o algo que ya estaba pago.
  pago_virtual      CHAR(1) NOT NULL DEFAULT 'N',
  pagado_al_reenvio CHAR(1) NOT NULL DEFAULT 'N',
  valor             DOUBLE NOT NULL DEFAULT 0,
  -- El charset NO es capricho: tiene que ser el MISMO de log_evento_wompi.id_link
  -- (utf8mb3_unicode_ci). Si se deja en el utf8mb4 de la tabla, cruzarlas en el
  -- informe diario obliga a un CONVERT() que ademas tumba el indice.
  idlink            VARCHAR(30) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL DEFAULT '',
  explicacion       VARCHAR(500) NOT NULL DEFAULT '',
  PRIMARY KEY (id),
  KEY ix_pedido_reenvio_pedido (idpedido),
  KEY ix_pedido_reenvio_fecha (fecha_hora),
  KEY ix_pedido_reenvio_usuario (usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Si la tabla ya existia con el idlink en utf8mb4 (primera version de este
-- script), se corrige. Es gratis: la tabla estaba vacia.
ALTER TABLE pedido_reenvio
  MODIFY idlink VARCHAR(30) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL DEFAULT '';

-- A quien le llega el informe diario. Va en general.parametros_correo, que es
-- donde viven los destinatarios de todos los informes de Servicios (una fila por
-- persona), y no quemado en el codigo, que es el error que tenia el correo viejo.
INSERT IGNORE INTO general.parametros_correo (valorparametro, correo)
VALUES ('REENVIOPAGOVIRTUAL', 'tecnologia@pizzaamericana.com.co');

-- ============================================================================
-- COMPROBACION
-- ============================================================================
SELECT COUNT(*) AS filas_bitacora FROM pedido_reenvio;
SELECT valorparametro, correo FROM general.parametros_correo
 WHERE valorparametro = 'REENVIOPAGOVIRTUAL';
