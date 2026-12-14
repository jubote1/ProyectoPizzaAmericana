-- Horas de las personas de medio tiempo no vinculadas: registro, aprobacion e informe semanal.
-- Base: central. Se puede correr varias veces.

CREATE TABLE IF NOT EXISTS pizzaamericana.registro_horas (
  idregistro       INT          NOT NULL AUTO_INCREMENT,
  idusuario        INT          NOT NULL,
  fecha            DATE         NOT NULL,
  hora_ingreso     TIME         NOT NULL,
  hora_salida      TIME         NOT NULL,
  minutos          INT          NOT NULL,
  observacion      VARCHAR(200) NULL,
  estado           VARCHAR(10)  NOT NULL DEFAULT 'PENDIENTE',
  creado           DATETIME     NOT NULL,
  idusuario_revisa INT          NULL,
  fecha_revision   DATETIME     NULL,
  motivo_rechazo   VARCHAR(200) NULL,
  PRIMARY KEY (idregistro),
  KEY idx_registro_horas_usuario (idusuario, fecha),
  KEY idx_registro_horas_estado (estado, fecha)
);

-- Una fila por semana informada: evita que el correo salga dos veces.
CREATE TABLE IF NOT EXISTS pizzaamericana.registro_horas_envio (
  semana_inicio DATE     NOT NULL,
  enviado       DATETIME NOT NULL,
  PRIMARY KEY (semana_inicio)
);

INSERT IGNORE INTO pizzaamericana.rol (nombre, descripcion, activo) VALUES
  ('Registro de Horas Medio Tiempo', 'Registra cada dia las horas que trabajo', 'S'),
  ('Aprobador de Horas Medio Tiempo', 'Aprueba o rechaza las horas de medio tiempo', 'S');

-- Modulo 5: Personal y Gerencia
INSERT IGNORE INTO pizzaamericana.pantalla (nombre, idmodulo, url_html, orden, activo) VALUES
  ('Registrar mis horas', 5, 'RegistroHorasMedioTiempo.html', 90, 'S'),
  ('Aprobar horas de medio tiempo', 5, 'AprobacionHorasMedioTiempo.html', 91, 'S');

INSERT IGNORE INTO pizzaamericana.pantalla_servlet (idpantalla, patron_url)
  SELECT idpantalla, '/RegistroHorasMT' FROM pizzaamericana.pantalla WHERE url_html = 'RegistroHorasMedioTiempo.html';
INSERT IGNORE INTO pizzaamericana.pantalla_servlet (idpantalla, patron_url)
  SELECT idpantalla, '/AprobacionHorasMT' FROM pizzaamericana.pantalla WHERE url_html = 'AprobacionHorasMedioTiempo.html';

INSERT IGNORE INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
  SELECT r.idrol, p.idpantalla FROM pizzaamericana.rol r, pizzaamericana.pantalla p
  WHERE r.nombre = 'Registro de Horas Medio Tiempo' AND p.url_html = 'RegistroHorasMedioTiempo.html';
INSERT IGNORE INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
  SELECT r.idrol, p.idpantalla FROM pizzaamericana.rol r, pizzaamericana.pantalla p
  WHERE r.nombre IN ('Aprobador de Horas Medio Tiempo', 'Superadministrador')
    AND p.url_html = 'AprobacionHorasMedioTiempo.html';

-- Alejandra Florez y Salome Cadavid no tenian rol (veian el menu viejo de operario):
-- se les deja tambien el de Operario para que no lo pierdan.
INSERT IGNORE INTO pizzaamericana.usuario_rol (idusuario, idrol)
  SELECT u.id, r.idrol FROM pizzaamericana.usuario u, pizzaamericana.rol r
  WHERE u.nombre IN ('laflorezab', 'scadavidav') AND r.nombre IN ('Operario', 'Registro de Horas Medio Tiempo');

-- Marian Bran y Andres Loaiza aprueban.
INSERT IGNORE INTO pizzaamericana.usuario_rol (idusuario, idrol)
  SELECT u.id, r.idrol FROM pizzaamericana.usuario u, pizzaamericana.rol r
  WHERE u.nombre IN ('mbranp', 'afloaizam') AND r.nombre = 'Aprobador de Horas Medio Tiempo';

-- A quien le llega el informe de los lunes.
INSERT IGNORE INTO general.parametros_correo (valorparametro, correo) VALUES
  ('REPORTEHORASMEDIOTIEMPO', 'monibote2019@gmail.com'),
  ('REPORTEHORASMEDIOTIEMPO', 'monibote1@gmail.com'),
  ('REPORTEHORASMEDIOTIEMPO', 'jubote1@gmail.com');
