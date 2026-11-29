-- =============================================================================
-- MIGRACIÓN: Calendario y Planificador de Fechas Especiales y Eventos del Negocio
-- Fecha: 2026-11-29
-- Autor: Equipo Antigravity / Juan David
-- Propósito:
--   1. Crear tabla pizzaamericana.calendario_evento para registrar partidos de
--      fútbol, días festivos (Velitas, Navidad), conciertos, quincenas y eventos
--      operativos que impactan la demanda de Pizza Americana.
--   2. Registrar la pantalla CalendarioEventos.html en seguridad.pantalla y
--      asignarla a Dirección General, Líderes de Zona, Contact Center, PQRS y CRM.
--   3. Insertar eventos iniciales de ejemplo (Velitas, Nacional vs Santa Fe, Novenas).
-- =============================================================================

USE pizzaamericana;

-- -----------------------------------------------------------------------------
-- 1. Tabla de Eventos y Fechas Especiales
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.calendario_evento (
    idevento           INT AUTO_INCREMENT PRIMARY KEY,
    fecha              DATE NOT NULL,
    hora               TIME NULL DEFAULT '00:00:00',
    titulo             VARCHAR(150) NOT NULL,
    categoria          VARCHAR(40) NOT NULL DEFAULT 'FESTIVO',
    descripcion        TEXT NULL,
    impacto_esperado   VARCHAR(20) NOT NULL DEFAULT 'ALTO',
    tiendas_afectadas  VARCHAR(150) NOT NULL DEFAULT 'TODAS',
    usuario_registra   VARCHAR(50) NOT NULL,
    creado_en          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_modifica   VARCHAR(50) NULL,
    modificado_en      DATETIME NULL,
    activo             CHAR(1) NOT NULL DEFAULT 'S',
    INDEX idx_cal_fecha (fecha),
    INDEX idx_cal_cat   (categoria),
    INDEX idx_cal_act   (activo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
  COMMENT='Calendario de fechas especiales, partidos, festivos y eventos del negocio.';

-- -----------------------------------------------------------------------------
-- 2. Eventos iniciales de demostración y calendario diciembre 2026
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO pizzaamericana.calendario_evento 
(fecha, hora, titulo, categoria, descripcion, impacto_esperado, tiendas_afectadas, usuario_registra)
VALUES
('2026-12-03', '20:00:00', 'Partido Nacional vs Santa Fe', 'FUTBOL', 'Partido decisivo de cuadrangulares semifinales. Alta demanda esperada en domicilios de 7:00 PM a 10:30 PM.', 'ALTO', 'TODAS', 'jdbotero'),
('2026-12-07', '18:00:00', 'Día de las Velitas (Día 1)', 'FESTIVO', 'Tradición de velitas con familias. Fuerte incremento de pedidos a domicilio y consumo familiar.', 'ALTO', 'TODAS', 'jdbotero'),
('2026-12-08', '00:00:00', 'Día de la Inmaculada Concepción (Velitas Día 2)', 'FESTIVO', 'Festivo nacional. Consumo sostenido todo el día en mostrador y domicilio.', 'ALTO', 'TODAS', 'jdbotero'),
('2026-12-15', '00:00:00', 'Pago de Prima Navideña y Quincena', 'COMERCIAL', 'Inicio de temporada fuerte de consumo navideño. Clientes con liquidez.', 'ALTO', 'TODAS', 'jdbotero'),
('2026-12-16', '19:00:00', 'Inicio de Novenas Navideñas (Día 1)', 'FESTIVO', 'Primer día de novenas. Alta demanda corporativa y de reuniones de amigos/familias.', 'ALTO', 'TODAS', 'jdbotero'),
('2026-12-24', '18:00:00', 'Nochebuena / Navidad', 'FESTIVO', 'Celebración de Navidad. Horario operativo ajustado en tiendas según programación.', 'ALTO', 'TODAS', 'jdbotero'),
('2026-12-31', '18:00:00', 'Fin de Año', 'FESTIVO', 'Despedida de año 2026.', 'ALTO', 'TODAS', 'jdbotero');

-- -----------------------------------------------------------------------------
-- 3. Registro de Pantalla en la tabla seguridad.pantalla
--    Ubicación: Módulo 'Eventos Especiales' (idmodulo 10)
-- -----------------------------------------------------------------------------
INSERT INTO pizzaamericana.pantalla (nombre, url_html, idmodulo, orden, activo)
SELECT 'Calendario de Eventos y Fechas Especiales', 'CalendarioEventos.html', 10, 25, 'S'
WHERE NOT EXISTS (SELECT 1 FROM pizzaamericana.pantalla WHERE url_html = 'CalendarioEventos.html');

UPDATE pizzaamericana.pantalla
   SET nombre = 'Calendario de Eventos y Fechas Especiales',
       idmodulo = 10,
       orden = 25,
       activo = 'S'
 WHERE url_html = 'CalendarioEventos.html';

-- -----------------------------------------------------------------------------
-- 4. Asignación de Roles para CalendarioEventos.html
--    Roles: Superadministrador, Líder Administrativo (Zonas), Administrador PQRS/Contact Center,
--           Gerencia, Operario.
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
SELECT r.idrol, p.idpantalla
FROM pizzaamericana.rol r
CROSS JOIN pizzaamericana.pantalla p
WHERE p.url_html = 'CalendarioEventos.html'
  AND r.nombre IN ('Superadministrador', 'Líder Administrativo', 'Administrador PQRS/Contact Center', 'Gerencia', 'Operario', 'Administrador');
