-- ---------------------------------------------------------------------------
-- AUTOGESTION DE PEDIDOS (pantalla Autogestion.html)
--
-- Aditivo e idempotente: se puede correr dos veces. Corre tal cual en HeidiSQL
-- contra el servidor central.
--
-- QUE HACE
--   1. Crea la tabla de auditoria autogestion_consulta.
--   2. Registra la pantalla en Pedidos > Consulta de pedidos.
--   3. La asigna a "Administrador de Tienda", a "Superadministrador" y a un rol
--      nuevo "Supervisor de Zona", que se le da a vpsalazar y ddmirandap.
--   4. Clasifica el servicio en servicio_acceso (exige sesion).
--   5. Deja los tres parametros de la central telefonica. La CLAVE queda vacia:
--      se pone a mano y NO va en el repositorio (ver docs/AUTOGESTION.md).
-- ---------------------------------------------------------------------------

USE pizzaamericana;

CREATE TABLE IF NOT EXISTS autogestion_consulta (
  idconsulta    BIGINT NOT NULL AUTO_INCREMENT,
  fecha         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  idusuario     INT NOT NULL,
  usuario       VARCHAR(50) NOT NULL DEFAULT '',
  accion        VARCHAR(12) NOT NULL,
  idtienda      INT NOT NULL,
  numero_tienda INT NOT NULL,
  detalle       VARCHAR(200) NOT NULL DEFAULT '',
  PRIMARY KEY (idconsulta),
  KEY idx_autogestion_fecha (fecha),
  KEY idx_autogestion_usuario (idusuario, fecha)
);

INSERT IGNORE INTO pantalla (nombre, idmodulo, url_html, orden, activo)
VALUES (CONCAT('Autogesti', CHAR(243 USING latin1), 'n de Pedidos'), 14, 'Autogestion.html', 5, 'S');

INSERT IGNORE INTO rol (nombre, descripcion, activo)
VALUES ('Supervisor de Zona', 'Supervisores de operaciones de zona', 'S');

INSERT IGNORE INTO rol_pantalla (idrol, idpantalla)
SELECT r.idrol, p.idpantalla
FROM rol r JOIN pantalla p ON p.url_html = 'Autogestion.html'
WHERE r.nombre IN ('Administrador de Tienda', 'Superadministrador', 'Supervisor de Zona');

INSERT IGNORE INTO usuario_rol (idusuario, idrol)
SELECT u.id, r.idrol
FROM usuario u JOIN rol r ON r.nombre = 'Supervisor de Zona'
WHERE u.nombre IN ('vpsalazar', 'ddmirandap');

INSERT IGNORE INTO servicio_acceso (patron_url, clase, modo, riesgo, nota)
VALUES ('/AutogestionPedidos', 'SESION', 'ENFORCE', 'alto',
        'Pedido del dia, datos del cliente y grabaciones. El servlet valida ademas el permiso.');

INSERT IGNORE INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod) VALUES
('CENTRALTELEFONICAURL', 0, 'https://172.19.0.180/pa_llamadas/index.php', 0),
('CENTRALTELEFONICAHUELLA', 0, 'baeda0b4e227583acc8be2663bf93a75d59279bc4effc0cfeafcbe8d0d287d6c', 0),
('CENTRALTELEFONICATOKEN', 0, '', 0);

-- PARA DEVOLVERLO
--   DELETE rp FROM rol_pantalla rp JOIN pantalla p USING (idpantalla) WHERE p.url_html = 'Autogestion.html';
--   UPDATE pantalla SET activo = 'N' WHERE url_html = 'Autogestion.html';
