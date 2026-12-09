-- =====================================================================================
-- Token de aplicacion para la app de domiciliarios y la app de operaciones.
-- 9-dic-2026.
--
-- POR QUE
-- Los servicios que consumen esas dos apps no piden NINGUNA credencial: quien conozca la
-- URL los llama. No se pueden cerrar de golpe porque las apps se distribuyen por Play
-- Store y no se puede obligar a actualizar el mismo dia.
--
-- QUE HACE ESTE MODELO
-- 1. /AppLogin entrega un token por persona, con vencimiento, guardado aqui (solo el
--    resumen SHA-256; el token en claro NUNCA se guarda).
-- 2. Los servicios de la lista aceptan ese token en el encabezado Authorization.
-- 3. CONVIVENCIA: mientras APPTOKENMODO siga en LOG, una llamada SIN token se responde
--    igual que hoy y solo se anota. Se pasa a ENFORCE cuando el log muestre cero
--    llamadas sin token, no en una fecha fija.
--
-- NADA DE ESTO BLOQUEA AL CORRERLO. Las dos llaves (APPTOKENMODO y app_servicio.modo)
-- arrancan en LOG.
-- =====================================================================================

-- -------------------------------------------------------------------------------------
-- 1. Los tokens vivos
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.app_token (
  idtoken        INT NOT NULL AUTO_INCREMENT,
  aplicacion     ENUM('DOMICILIARIOS','OPERACIONES') NOT NULL,
  token_hash     CHAR(64) NOT NULL          COMMENT 'SHA-256 en hexadecimal del token. El token en claro no se guarda.',
  idempleado     INT NOT NULL DEFAULT 0     COMMENT 'general.empleado.id cuando se pudo resolver; 0 si el usuario es local de la tienda',
  idtienda       INT NOT NULL DEFAULT 0,
  nombre         VARCHAR(100) NOT NULL DEFAULT '',
  administrador  CHAR(1) NOT NULL DEFAULT 'N',
  emitido        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  vence          DATETIME NOT NULL,
  ultimo_uso     DATETIME DEFAULT NULL,
  usos           INT NOT NULL DEFAULT 0,
  revocado       CHAR(1) NOT NULL DEFAULT 'N',
  revocado_por   VARCHAR(50) DEFAULT NULL,
  revocado_el    DATETIME DEFAULT NULL,
  ip_emision     VARCHAR(45) NOT NULL DEFAULT '',
  version_app    VARCHAR(30) NOT NULL DEFAULT '',
  PRIMARY KEY (idtoken),
  UNIQUE KEY uk_app_token_hash (token_hash),
  KEY ix_app_token_empleado (aplicacion, idempleado, vence),
  KEY ix_app_token_vence (vence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Tokens vivos de las apps moviles. Borrar una fila = sacar a esa persona.';

-- -------------------------------------------------------------------------------------
-- 2. Que servicio pertenece a que app, y en que modo esta cada uno
--    (igual que servicio_acceso: se edita sin desplegar, se relee cada 60 segundos)
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.app_servicio (
  patron_url   VARCHAR(150) NOT NULL      COMMENT 'Ruta del servlet sin el contexto, ej. /ConsultarDesempenoDomiciliario',
  aplicacion   ENUM('DOMICILIARIOS','OPERACIONES') NOT NULL,
  modo         ENUM('LOG','ENFORCE') NOT NULL DEFAULT 'LOG',
  confirmado   CHAR(1) NOT NULL DEFAULT 'N' COMMENT 'S cuando quien mantiene la app confirmo que es suyo',
  nota         VARCHAR(300) DEFAULT NULL,
  actualizado  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (patron_url)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Servicios que consumen las apps moviles y su modo de exigencia de token.';

-- App de domiciliarios: confirmados por la traza del 6 al 9 de diciembre
-- (cientos de IP distintas de redes celulares, sin sesion y sin referer).
INSERT INTO pizzaamericana.app_servicio (patron_url, aplicacion, modo, confirmado, nota) VALUES
 ('/AvanzarEstadoPedidoDomicilioLog','DOMICILIARIOS','LOG','S','Avanza el estado del pedido. 391 IP distintas.'),
 ('/RegistroAlertaEntregaDom',       'DOMICILIARIOS','LOG','S','Registra alerta de entrega. 380 IP distintas.'),
 ('/ConsultarConteoPedidosDomiciliario','DOMICILIARIOS','LOG','S','442 IP distintas.'),
 ('/ConsultarDesempenoDomiciliario', 'DOMICILIARIOS','LOG','S','Hoy entrega el desempeno de CUALQUIER idempleado.'),
 ('/ConsultarDomiciliariosActivos',  'DOMICILIARIOS','LOG','S','Hoy entrega nombre y cedula de los activos sin pedir nada.'),
 ('/ObtenerResumenDomiciliarioAppV2','DOMICILIARIOS','LOG','S','111 IP distintas.'),
 ('/ObtenerResumenDomiciliarioApp',  'DOMICILIARIOS','LOG','N','Version vieja del anterior; se deja por si queda app sin actualizar.')
ON DUPLICATE KEY UPDATE aplicacion=VALUES(aplicacion), nota=VALUES(nota);

-- App de operaciones (administradores). Pocas IP distintas: hay que confirmarlas con
-- quien mantiene esa app antes de ponerles ENFORCE, por eso confirmado='N'.
INSERT INTO pizzaamericana.app_servicio (patron_url, aplicacion, modo, confirmado, nota) VALUES
 ('/AprobarEgresoServicio',          'OPERACIONES','LOG','N','APRUEBA UN EGRESO pidiendo solo idtienda e idegreso. Lo mas grave de la lista.'),
 ('/ObtenerEgresosServicio',         'OPERACIONES','LOG','N','8 IP distintas.'),
 ('/ObtenerMonitoreoEstadoPedido',   'OPERACIONES','LOG','N','7 IP distintas. Confirmar si es la app o una pantalla.'),
 ('/GenerarReporteOperacionVenta',   'OPERACIONES','LOG','N','6 IP distintas. Confirmar si es la app o una pantalla.'),
 ('/ObtenerHorariosAdministradoresDia','OPERACIONES','LOG','N','5 IP distintas.'),
 ('/ConsultarEstadosPedidoTienda',   'OPERACIONES','LOG','N','4 IP distintas.')
ON DUPLICATE KEY UPDATE aplicacion=VALUES(aplicacion), nota=VALUES(nota);

-- -------------------------------------------------------------------------------------
-- 3. Los interruptores
-- -------------------------------------------------------------------------------------
-- LOG: una llamada sin token se responde igual que hoy y se anota.
-- ENFORCE: una llamada sin token a un servicio con modo=ENFORCE recibe 401.
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('APPTOKENMODO', 0, 'LOG', 0)
ON DUPLICATE KEY UPDATE valorparametro = valorparametro;

-- Horas que dura un token. Un turno largo con margen.
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('APPTOKENHORAS', 16, '', 0)
ON DUPLICATE KEY UPDATE valorparametro = valorparametro;

-- -------------------------------------------------------------------------------------
-- 4. /AppLogin tiene que poder entrar sin sesion: es la puerta.
-- -------------------------------------------------------------------------------------
INSERT INTO pizzaamericana.servicio_acceso (patron_url, clase, modo, riesgo, nota)
VALUES ('/AppLogin','PUBLICO','LOG','alto','Ingreso de las apps moviles. Valida clave y entrega token. Tiene su propio freno de intentos.')
ON DUPLICATE KEY UPDATE clase='PUBLICO', nota=VALUES(nota);

-- -------------------------------------------------------------------------------------
-- 5. Los servicios nuevos de la App de Operaciones ya traen su propia llave.
--    Validan el token de Firebase ellos mismos (FirebaseAuthHelper) y responden 401 sin
--    el, asi que NO van en app_servicio: no hay nada que exigirles desde el filtro.
--    Se clasifican como EXTERNO para que el control de acceso general no los marque.
-- -------------------------------------------------------------------------------------
INSERT INTO pizzaamericana.servicio_acceso (patron_url, clase, modo, riesgo, nota) VALUES
 ('/ObtenerPermisosAPP','EXTERNO','LOG','medio','App de Operaciones. Valida token de Firebase por si misma (FirebaseAuthHelper) y responde 401 sin el.'),
 ('/ObtenerActasAPP','EXTERNO','LOG','medio','App de Operaciones. Valida token de Firebase por si misma.'),
 ('/ObtenerTiposActaAPP','EXTERNO','LOG','bajo','App de Operaciones. Valida token de Firebase por si misma.'),
 ('/GuardarActaAPP','EXTERNO','LOG','alto','App de Operaciones. Escribe actas. Valida token de Firebase por si misma.')
ON DUPLICATE KEY UPDATE clase=VALUES(clase), nota=VALUES(nota);
