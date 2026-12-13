-- SEMAFORO DE RAPPI CARGO Y PROPINA AL REPARTIDOR
--
-- Antes de crear la orden, la pantalla de Cargo le pregunta a Cargo si hay
-- disponibilidad (v3/order-validate, que no crea nada) y mira como le fue a la
-- tienda con la orden anterior. Si no esta en verde, muestra el motivo y deja
-- ofrecer propina (la paga Pizza Americana). Ademas avisa de las ordenes que
-- llevan varios minutos sin repartidor.
--
-- Idempotente: se puede correr dos veces. Sin correrla, todo funciona como antes.

CREATE TABLE IF NOT EXISTS pizzaamericana.rappi_cargo_semaforo (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  fecha       DATETIME     NOT NULL,
  accion      VARCHAR(10)  NOT NULL COMMENT 'CONSULTA o CREACION',
  idpedido    INT          NOT NULL DEFAULT 0,
  idtienda    INT          NOT NULL DEFAULT 0,
  usuario     VARCHAR(50)  NULL,
  nivel       VARCHAR(10)  NULL COMMENT 'VERDE, AMARILLO, ROJO, GRIS',
  eta         INT          NOT NULL DEFAULT 0 COMMENT 'minutos que estimo Cargo',
  motivos     VARCHAR(400) NULL,
  propina     INT          NOT NULL DEFAULT 0 COMMENT 'partner_tip: la paga la empresa',
  orden_cargo BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_rcs_fecha (fecha),
  KEY idx_rcs_pedido (idpedido)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci
  COMMENT='Semaforo de Rappi Cargo: consultas y ordenes creadas, con la propina';

-- RP_CARGO_SEMAFORO          1 prendido, 0 se crea como antes
-- RP_CARGO_PROPINA_MAX       tope en pesos; 0 no deja mandar propina. Cargo NO pone tope.
-- RP_CARGO_PROPINA_SIEMPRE   1 ofrece propina tambien en verde
-- RP_CARGO_ETA_ALERTA        desde cuantos minutos estimados se pone en amarillo (75 = 20% de las
--                            ordenes de nov-dic; con 65 saltaba en el 69%)
-- RP_CARGO_MIN_ALERTA        minutos sin repartidor para avisar
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto)
VALUES ('RP_CARGO_SEMAFORO', 1, 'Semaforo de Rappi Cargo antes de crear la orden (1 si, 0 no)');
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto)
VALUES ('RP_CARGO_PROPINA_MAX', 5000, 'Propina maxima al repartidor de Cargo, paga la empresa (0 = sin propina)');
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto)
VALUES ('RP_CARGO_PROPINA_SIEMPRE', 0, 'Ofrecer propina aun con el semaforo en verde (1 si, 0 no)');
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto)
VALUES ('RP_CARGO_ETA_ALERTA', 75, 'Minutos estimados por Cargo desde los que el semaforo pasa a amarillo');
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto)
VALUES ('RP_CARGO_MIN_ALERTA', 15, 'Minutos sin repartidor para avisar en la pantalla de Cargo');

INSERT IGNORE INTO pizzaamericana.servicio_acceso (patron_url, clase, modo, riesgo, nota)
VALUES ('/SemaforoRappiCargo', 'SESION', 'LOG', 'bajo', 'semaforo de Rappi Cargo 2026-12-13');
