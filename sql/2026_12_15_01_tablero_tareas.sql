-- Tablero de tareas del equipo, estilo Jira simplificado: columnas, arrastrar
-- entre ellas, responsable, fecha de compromiso y anotaciones.
-- Base: central (172.19.0.25). Se puede correr varias veces.

-- ---------------------------------------------------------------------------
-- LAS COLUMNAS DEL TABLERO
--
-- Van en tabla y no quemadas en el codigo para que agregar, renombrar o
-- reordenar una columna sea una fila, no un despliegue. 'es_final' marca las
-- columnas cuyas tarjetas ya no son pendientes: sirve para no contarlas y para
-- que la columna arranque colapsada.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.tablero_estado (
  idestado INT         NOT NULL AUTO_INCREMENT,
  nombre   VARCHAR(40) NOT NULL,
  orden    INT         NOT NULL DEFAULT 0,
  es_final CHAR(1)     NOT NULL DEFAULT 'N',
  activo   CHAR(1)     NOT NULL DEFAULT 'S',
  PRIMARY KEY (idestado),
  UNIQUE KEY uk_tablero_estado_nombre (nombre)
);

INSERT IGNORE INTO pizzaamericana.tablero_estado (nombre, orden, es_final, activo) VALUES
  ('Nuevas',     10, 'N', 'S'),
  ('En cola',    20, 'N', 'S'),
  ('En proceso', 30, 'N', 'S'),
  ('Finalizada', 40, 'S', 'S');

-- ---------------------------------------------------------------------------
-- A QUIEN SE LE ASIGNA
--
-- Tabla propia y NO una llave a usuario a proposito: de las cinco personas del
-- equipo solo dos tienen usuario en el central (jdbotero y jddiaz). Si manana
-- se les crea usuario, se llena idusuario y nada mas cambia.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.tablero_persona (
  idpersona INT         NOT NULL AUTO_INCREMENT,
  nombre    VARCHAR(80) NOT NULL,
  area      VARCHAR(40) NOT NULL,
  idusuario INT         NULL,
  orden     INT         NOT NULL DEFAULT 0,
  activo    CHAR(1)     NOT NULL DEFAULT 'S',
  PRIMARY KEY (idpersona),
  UNIQUE KEY uk_tablero_persona_nombre (nombre)
);

INSERT IGNORE INTO pizzaamericana.tablero_persona (nombre, area, orden, activo) VALUES
  ('Juan David Botero',   'Tecnologia', 10, 'S'),
  ('Juan Andres Acevedo', 'Tecnologia', 20, 'S'),
  ('Andres Eduardo Flores','Tecnologia', 30, 'S'),
  ('Maria Isabel',        'Tecnologia', 40, 'S'),
  ('Juan David Diaz',     'Mercadeo',   50, 'S');

-- Las dos que si tienen usuario quedan enlazadas.
UPDATE pizzaamericana.tablero_persona p
  JOIN pizzaamericana.usuario u ON u.nombre = 'jdbotero'
  SET p.idusuario = u.id
  WHERE p.nombre = 'Juan David Botero' AND p.idusuario IS NULL;
UPDATE pizzaamericana.tablero_persona p
  JOIN pizzaamericana.usuario u ON u.nombre = 'jddiaz'
  SET p.idusuario = u.id
  WHERE p.nombre = 'Juan David Diaz' AND p.idusuario IS NULL;

-- ---------------------------------------------------------------------------
-- LAS TARJETAS
--
-- 'orden' es la posicion DENTRO de su columna: lo que deja el arrastre. Se
-- reescribe por columna cada vez que alguien suelta una tarjeta.
-- 'solicitante' es texto libre y no una llave: quien pide una tarea suele ser
-- alguien de operacion o del contact que no tiene por que estar en un catalogo.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.tablero_tarea (
  idtarea          INT          NOT NULL AUTO_INCREMENT,
  titulo           VARCHAR(150) NOT NULL,
  descripcion      TEXT         NULL,
  idestado         INT          NOT NULL,
  idpersona        INT          NULL,
  solicitante      VARCHAR(80)  NULL,
  fecha_compromiso DATE         NULL,
  orden            INT          NOT NULL DEFAULT 0,
  creado           DATETIME     NOT NULL,
  idusuario_crea   INT          NULL,
  actualizado      DATETIME     NULL,
  PRIMARY KEY (idtarea),
  KEY idx_tablero_tarea_estado (idestado, orden),
  KEY idx_tablero_tarea_persona (idpersona),
  KEY idx_tablero_tarea_compromiso (fecha_compromiso)
);

-- ---------------------------------------------------------------------------
-- LAS ANOTACIONES
--
-- Solo se agregan; no se editan ni se borran. Una anotacion es lo que alguien
-- dijo en un momento: corregirla despues borraria el rastro, que es justo para
-- lo que sirve.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.tablero_nota (
  idnota    INT      NOT NULL AUTO_INCREMENT,
  idtarea   INT      NOT NULL,
  texto     TEXT     NOT NULL,
  autor     VARCHAR(100) NOT NULL,
  idusuario INT      NULL,
  creado    DATETIME NOT NULL,
  PRIMARY KEY (idnota),
  KEY idx_tablero_nota_tarea (idtarea, creado)
);

-- ---------------------------------------------------------------------------
-- MENU Y PERMISOS
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO pizzaamericana.rol (nombre, descripcion, activo) VALUES
  ('Tablero de Tareas', 'Ve y mueve las tareas del equipo de tecnologia', 'S');

-- Modulo 5: Personal y Gerencia
INSERT IGNORE INTO pizzaamericana.pantalla (nombre, idmodulo, url_html, orden, activo) VALUES
  ('Tablero de tareas', 5, 'TableroTareas.html', 95, 'S');

INSERT IGNORE INTO pizzaamericana.pantalla_servlet (idpantalla, patron_url)
  SELECT idpantalla, '/TableroTareas' FROM pizzaamericana.pantalla WHERE url_html = 'TableroTareas.html';

-- Quien ve el tablero:
--   Tablero de Tareas   el rol propio, para quien no cabe en ninguno de abajo
--   Superadministrador  ve todas las pantallas
--   Lider de Zona       Dairon Miranda y Vivian Salazar
--   Monitoreo Operativo los lideres del contact (Marian Bran, Andres Loaiza)
--
-- Se le da la pantalla al ROL y no a cada persona: asi, cuando entre o salga
-- un lider de zona, basta con el rol que ya le toca y nadie tiene que acordarse
-- de este tablero.
INSERT IGNORE INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
  SELECT r.idrol, p.idpantalla FROM pizzaamericana.rol r, pizzaamericana.pantalla p
  WHERE r.nombre IN ('Tablero de Tareas', 'Superadministrador', 'Lider de Zona', 'Monitoreo Operativo')
    AND p.url_html = 'TableroTareas.html';

-- Ana Maria Foronda no esta en ninguno de esos roles, y Juan David Botero y
-- Juan David Diaz son los dos del equipo que hoy tienen usuario en el central.
INSERT IGNORE INTO pizzaamericana.usuario_rol (idusuario, idrol)
  SELECT u.id, r.idrol FROM pizzaamericana.usuario u, pizzaamericana.rol r
  WHERE u.nombre IN ('jdbotero', 'jddiaz', 'amforonda') AND r.nombre = 'Tablero de Tareas';
