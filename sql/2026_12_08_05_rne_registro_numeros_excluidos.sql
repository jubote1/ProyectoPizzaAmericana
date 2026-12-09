-- REGISTRO DE NUMEROS EXCLUIDOS (RNE) DE LA CRC - Ley 2300 de 2023 "Dejen de fregar"
--
-- Antes de mandar publicidad hay que preguntarle a la CRC si la persona se
-- inscribio para no recibirla por ese canal (correo, WhatsApp, SMS, llamadas).
-- El servicio es el "Consulta por Web Service" del Portal de Tramites CRC:
-- POST https://tramitescrcom.gov.co/excluidosback/consultaMasiva/validarExcluidos
-- con un token JWT de la empresa (vale 6 meses y se renueva por servicio).
-- Ver docs/seguridad y la clase utilidadesCC.RegistroNumerosExcluidos.
--
-- Idempotente: se puede correr dos veces sin danar nada.

-- 1) El token de la empresa. Va en su propia tabla y no en general.parametros
--    porque un JWT no cabe seguro en valortexto (500), y porque se renueva solo:
--    al renovarlo la CRC invalida el anterior, asi que tiene que haber UN solo
--    lugar de donde se lee y donde se escribe.
CREATE TABLE IF NOT EXISTS crm.rne_token (
  id             TINYINT      NOT NULL,
  token          TEXT         NULL,
  vence_en       DATETIME     NULL COMMENT 'el exp del JWT; se renueva cuando faltan menos de 30 dias',
  actualizado_en DATETIME     NULL,
  actualizado_por VARCHAR(50) NULL COMMENT 'quien lo pego, o RENOVACION-AUTOMATICA',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci
  COMMENT='Token del servicio web del RNE de la CRC. Una sola fila, id = 1';

INSERT IGNORE INTO crm.rne_token (id, token, vence_en, actualizado_en, actualizado_por)
VALUES (1, NULL, NULL, NULL, NULL);

-- 2) Cada consulta que se le hizo a la CRC: es la prueba de que se consulto
--    ANTES de enviar, que es justo lo que pide la ley.
CREATE TABLE IF NOT EXISTS crm.rne_consulta (
  idconsulta   BIGINT       NOT NULL AUTO_INCREMENT,
  fecha        DATETIME     NOT NULL,
  tipo         CHAR(3)      NOT NULL COMMENT 'COR correo, TEL telefono',
  origen       VARCHAR(60)  NOT NULL COMMENT 'por ejemplo ENVIO 312, o PRUEBA',
  enviados     INT          NOT NULL DEFAULT 0 COMMENT 'cuantas llaves se preguntaron',
  inscritos    INT          NOT NULL DEFAULT 0 COMMENT 'cuantas devolvio la CRC (estan en el RNE)',
  excluidos    INT          NOT NULL DEFAULT 0 COMMENT 'de esas, cuantas no aceptan el canal del envio',
  http         INT          NOT NULL DEFAULT 0,
  error        VARCHAR(400) NULL,
  milisegundos INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (idconsulta),
  KEY idx_rne_consulta_fecha (fecha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci
  COMMENT='Bitacora de consultas al RNE de la CRC';

-- 3) Lo ultimo que dijo la CRC de cada correo o telefono inscrito. Solo entran
--    los que la CRC devuelve: si una llave no aparece, no esta en el RNE.
--    Los valores S/N son los de la CRC: S = SI acepta ese canal, N = NO.
CREATE TABLE IF NOT EXISTS crm.rne_inscrito (
  tipo           CHAR(3)      NOT NULL COMMENT 'COR o TEL',
  llave          VARCHAR(120) NOT NULL COMMENT 'correo en minuscula, o telefono de 10 digitos',
  correo         CHAR(1)      NULL,
  aplicacion     CHAR(1)      NULL COMMENT 'WhatsApp y mensajeria por aplicaciones o web',
  sms            CHAR(1)      NULL,
  llamada        CHAR(1)      NULL,
  tipo_linea     VARCHAR(20)  NULL COMMENT 'Movil o Fijo',
  inscrito_desde DATETIME     NULL COMMENT 'fechaCreacion que devuelve la CRC',
  primera_vez    DATETIME     NOT NULL,
  ultima_vez     DATETIME     NOT NULL COMMENT 'ultima consulta en que aparecio',
  PRIMARY KEY (tipo, llave)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_spanish_ci
  COMMENT='Correos y telefonos que la CRC reporto inscritos en el RNE';

-- 4) Interruptores.
--    RNEACTIVO: 0 = no se consulta (hasta tener el token); 1 = se consulta antes
--    de cada envio, y si la consulta falla NO se envia.
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('RNEACTIVO', 0,
        'Consultar el Registro de Numeros Excluidos de la CRC antes de enviar publicidad (1 si, 0 no)', NULL);

--    PUBLICIDADHORARIOLEY: 1 = la publicidad solo sale en el horario del art. 3
--    de la Ley 2300 (lunes a viernes 7 a.m. a 7 p.m., sabados 8 a.m. a 3 p.m.,
--    nunca domingos ni festivos). 0 lo apaga, solo para una emergencia.
INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('PUBLICIDADHORARIOLEY', 1,
        'Publicidad solo en el horario de la Ley 2300: L-V 7-19, sabado 8-15, sin domingos ni festivos', NULL);

-- 5) Festivos de 2027. La tabla llegaba hasta el 25-dic-2026, y sin ellos el
--    horario de la ley dejaria salir publicidad un festivo.
INSERT INTO general.dia_festivo (fecha_festiva)
SELECT f.d FROM (
  SELECT DATE('2027-01-01') AS d UNION ALL SELECT '2027-01-11' UNION ALL SELECT '2027-03-22'
  UNION ALL SELECT '2027-03-25' UNION ALL SELECT '2027-03-26' UNION ALL SELECT '2027-05-01'
  UNION ALL SELECT '2027-05-10' UNION ALL SELECT '2027-05-31' UNION ALL SELECT '2027-06-07'
  UNION ALL SELECT '2027-07-05' UNION ALL SELECT '2027-07-20' UNION ALL SELECT '2027-08-07'
  UNION ALL SELECT '2027-08-16' UNION ALL SELECT '2027-10-18' UNION ALL SELECT '2027-11-01'
  UNION ALL SELECT '2027-11-15' UNION ALL SELECT '2027-12-08' UNION ALL SELECT '2027-12-25'
) f
WHERE NOT EXISTS (SELECT 1 FROM general.dia_festivo x WHERE x.fecha_festiva = f.d);

-- 6) El token se carga a mano UNA vez, cuando la empresa este inscrita en el
--    Portal de Tramites CRC (opcion "RNE Ley Dejen de Fregar" > "Consulta por
--    Servicio WEB" > "Generar token"). Desde ahi se renueva solo.
--    NO dejar el token en este archivo ni en ningun otro del repositorio:
--
--    UPDATE crm.rne_token SET token = '<pegar aqui>', vence_en = NULL,
--           actualizado_en = NOW(), actualizado_por = '<usuario>' WHERE id = 1;
--    UPDATE general.parametros SET valornumerico = 1 WHERE valorparametro = 'RNEACTIVO';
