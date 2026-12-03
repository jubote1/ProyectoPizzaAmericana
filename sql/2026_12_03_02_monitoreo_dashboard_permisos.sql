-- =====================================================================
-- PANTALLA "DASHBOARD DE MONITOREO EN VIVO" Y SU ROL RESTRINGIDO
-- Base de datos: pizzaamericana (central 172.19.0.25). Idempotente.
--
-- Registra DashboardMonitoreo.html en el menu dinamico bajo "Monitoreo"
-- (idmodulo = 3) y restringe su acceso exclusivamente a:
--   * Rol "Monitoreo Operativo": Marian Bran Pino (mbranp),
--     Andres Felipe Loaiza Moreno (afloaizam) y Juan David Botero Duque (jdbotero)
--   * Rol "Superadministrador" (solo jdbotero)
--
-- Nota: DashboardMonitoreoServlet valida sesion y MonitoreoDashboardCtrl.puedeVer()
-- en servidor, ademas de ocultarse en el menu dinamico para el resto de usuarios.
-- =====================================================================

-- 1. Rol especifico para el Dashboard de Monitoreo en Vivo
INSERT INTO pizzaamericana.rol (nombre, descripcion, activo)
SELECT 'Monitoreo Operativo',
       'Acceso al Dashboard de Monitoreo en Vivo (lider Contact Center y administrador).',
       'S'
WHERE NOT EXISTS (SELECT 1 FROM pizzaamericana.rol WHERE nombre = 'Monitoreo Operativo');

-- 2. Registrar la pantalla bajo el modulo Monitoreo (idmodulo = 3)
INSERT INTO pizzaamericana.pantalla (nombre, idmodulo, url_html, orden, activo)
SELECT 'Dashboard de Monitoreo en Vivo', 3, 'DashboardMonitoreo.html', 5, 'S'
WHERE NOT EXISTS (SELECT 1 FROM pizzaamericana.pantalla WHERE url_html = 'DashboardMonitoreo.html');

-- 3. Permitir la pantalla unicamente a Monitoreo Operativo y Superadministrador
DELETE rp
FROM pizzaamericana.rol_pantalla rp
JOIN pizzaamericana.pantalla p ON p.idpantalla = rp.idpantalla
JOIN pizzaamericana.rol r ON r.idrol = rp.idrol
WHERE p.url_html = 'DashboardMonitoreo.html'
  AND r.nombre NOT IN ('Monitoreo Operativo', 'Superadministrador');

INSERT INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
SELECT r.idrol, p.idpantalla
FROM pizzaamericana.rol r
JOIN pizzaamericana.pantalla p ON p.url_html = 'DashboardMonitoreo.html'
WHERE r.nombre IN ('Monitoreo Operativo', 'Superadministrador')
  AND NOT EXISTS (
      SELECT 1 FROM pizzaamericana.rol_pantalla rp
      WHERE rp.idrol = r.idrol AND rp.idpantalla = p.idpantalla
  );

-- 4. Mapear servlet para SeguridadFilter
INSERT INTO pizzaamericana.pantalla_servlet (idpantalla, patron_url)
SELECT p.idpantalla, '/DashboardMonitoreo'
FROM pizzaamericana.pantalla p
WHERE p.url_html = 'DashboardMonitoreo.html'
  AND NOT EXISTS (
      SELECT 1 FROM pizzaamericana.pantalla_servlet ps
      WHERE ps.idpantalla = p.idpantalla AND ps.patron_url = '/DashboardMonitoreo'
  );

-- 5. Asignar el rol exclusivamente a Marian Bran, Andres Loaiza y Juan David Botero
DELETE ur
FROM pizzaamericana.usuario_rol ur
JOIN pizzaamericana.rol r ON r.idrol = ur.idrol
JOIN pizzaamericana.usuario u ON u.id = ur.idusuario
WHERE r.nombre = 'Monitoreo Operativo'
  AND u.nombre NOT IN ('mbranp', 'afloaizam', 'jdbotero');

INSERT INTO pizzaamericana.usuario_rol (idusuario, idrol)
SELECT u.id, r.idrol
FROM pizzaamericana.usuario u
JOIN pizzaamericana.rol r ON r.nombre = 'Monitoreo Operativo'
WHERE u.nombre IN ('mbranp', 'afloaizam', 'jdbotero')
  AND u.activo = 1
  AND NOT EXISTS (
      SELECT 1 FROM pizzaamericana.usuario_rol ur
      WHERE ur.idusuario = u.id AND ur.idrol = r.idrol
  );

-- 6. Verificacion
SELECT u.id, u.nombre AS usuario, u.nombre_largo, r.nombre AS rol
FROM pizzaamericana.usuario_rol ur
JOIN pizzaamericana.usuario u ON u.id = ur.idusuario
JOIN pizzaamericana.rol r ON r.idrol = ur.idrol
WHERE r.nombre IN ('Monitoreo Operativo', 'Superadministrador')
ORDER BY r.nombre, u.id;
