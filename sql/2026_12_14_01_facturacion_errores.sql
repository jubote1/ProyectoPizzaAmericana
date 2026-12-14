-- =====================================================================
-- FACTURACION ELECTRONICA: CRUCE CON LA DIAN, ERRORES POR TRAMITAR Y ALERTA
-- Se corre UNA vez en el CENTRAL (172.19.0.25). Idempotente: se puede volver a correr.
--
-- Orden de despliegue: 1) este script  2) war del central  3) jar RevisionFacturacionElectronica y su cron.
-- =====================================================================

-- Los documentos del archivo que se descarga de la DIAN. Solo lo necesario para cruzar: no se guardan
-- nombres, NIT ni ningun dato del cliente.
CREATE TABLE IF NOT EXISTS datamart.dian_documento (
  cufe           VARCHAR(120) NOT NULL,
  tipo           CHAR(2)      NOT NULL COMMENT 'FE factura, NC nota credito',
  prefijo        VARCHAR(10)  NOT NULL DEFAULT '',
  folio          VARCHAR(20)  NOT NULL DEFAULT '',
  fecha_emision  DATE         NOT NULL,
  total          DECIMAL(14,2) NOT NULL DEFAULT 0,
  usuario        VARCHAR(50)  NOT NULL DEFAULT '',
  cargado_en     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (cufe),
  KEY ix_dian_fecha (fecha_emision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Pedidos que la tienda intento facturar y quedaron sin factura. Los escribe RevisionFacturacionElectronica.
CREATE TABLE IF NOT EXISTS datamart.facturacion_pendiente (
  idtienda        INT          NOT NULL,
  idpedidotienda  INT          NOT NULL,
  fecha_pedido    DATE         NOT NULL,
  valor           DECIMAL(14,2) NOT NULL DEFAULT 0,
  codigo          INT          NOT NULL DEFAULT 0,
  motivo          VARCHAR(300) NOT NULL DEFAULT '',
  reintentable    CHAR(1)      NOT NULL DEFAULT 'N',
  ultimo_intento  DATETIME     NULL,
  detectado_en    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idtienda, idpedidotienda),
  KEY ix_pend_fecha (fecha_pedido)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Que se hizo con cada error. La clave es PEDIDO:<tienda>:<pedido> o DIAN:<cufe>.
CREATE TABLE IF NOT EXISTS datamart.facturacion_tramite (
  clave           VARCHAR(150) NOT NULL,
  estado          VARCHAR(12)  NOT NULL DEFAULT 'PENDIENTE' COMMENT 'PENDIENTE, EN_TRAMITE, RESUELTO, NO_APLICA',
  nota            VARCHAR(500) NOT NULL DEFAULT '',
  usuario         VARCHAR(50)  NOT NULL DEFAULT '',
  actualizado_en  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (clave)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Para no repetir la misma alerta de una tienda mas de una vez al dia.
CREATE TABLE IF NOT EXISTS datamart.facturacion_alerta (
  idtienda    INT         NOT NULL,
  tipo        VARCHAR(12) NOT NULL,
  fecha       DATE        NOT NULL,
  enviado_en  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idtienda, tipo, fecha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Desde que fecha de pedido se buscan errores (octubre ya se concilio a mano con el contador).
INSERT IGNORE INTO general.parametros (valorparametro, valortexto) VALUES ('FACTELECDESDE', '2026-11-01');
-- Cuantos fallos seguidos en una tienda disparan la alerta.
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico) VALUES ('FACTELECFALLOS', 5);

-- Destinatarios de la alerta: arrancan siendo los de la red de seguridad de pedidos. Se cambian aqui.
INSERT IGNORE INTO general.parametros_correo (valorparametro, correo)
  SELECT 'FACTURACIONELECTRONICA', correo FROM general.parametros_correo
   WHERE valorparametro = 'REDSEGURIDADPEDIDO'
     AND NOT EXISTS (SELECT 1 FROM (SELECT valorparametro FROM general.parametros_correo) x
                      WHERE x.valorparametro = 'FACTURACIONELECTRONICA');

INSERT IGNORE INTO pizzaamericana.servicio_acceso (patron_url, clase, modo, riesgo, nota) VALUES
('/CargarArchivoDian','SESION','LOG','alto','carga del archivo de la DIAN, 2026-12-14'),
('/ConsultarErroresFacturacion','SESION','LOG','alto','cruce DIAN y errores, 2026-12-14'),
('/GestionarErrorFacturacion','SESION','LOG','alto','tramite y reintento de facturacion, 2026-12-14');

SELECT valorparametro, COUNT(*) AS destinatarios FROM general.parametros_correo
 WHERE valorparametro = 'FACTURACIONELECTRONICA' GROUP BY valorparametro;
