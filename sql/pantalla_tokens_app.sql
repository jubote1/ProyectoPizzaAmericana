-- =====================================================================================
-- Pantalla "Sesiones de las apps" (TokensApp.html). 9-dic-2026.
--
-- Muestra los tokens vivos de las apps moviles y deja revocar uno. Es lo que hace util
-- a la tabla app_token: sin pantalla, sacar a alguien que se fue o que perdio el
-- telefono obligaria a entrar a la base.
--
-- Va en el modulo Seguridad y SOLO para el Superadministrador: revocar saca a una
-- persona de la app en mitad de un turno.
-- =====================================================================================

INSERT INTO pizzaamericana.pantalla (nombre, idmodulo, url_html, orden, activo)
VALUES ('Sesiones de las Apps', 9, 'TokensApp.html', 40, 'S')
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre), idmodulo = VALUES(idmodulo),
                        orden = VALUES(orden), activo = 'S';

-- Los dos servicios quedan atados a la pantalla, para el SeguridadFilter.
INSERT INTO pizzaamericana.pantalla_servlet (idpantalla, patron_url)
SELECT p.idpantalla, s.patron_url
FROM pizzaamericana.pantalla p
JOIN (SELECT '/ConsultarTokensApp' AS patron_url
      UNION ALL SELECT '/RevocarTokenApp') s
WHERE p.url_html = 'TokensApp.html'
ON DUPLICATE KEY UPDATE idpantalla = VALUES(idpantalla);

-- Solo el Superadministrador.
INSERT INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
SELECT r.idrol, p.idpantalla
FROM pizzaamericana.rol r
JOIN pizzaamericana.pantalla p ON p.url_html = 'TokensApp.html'
WHERE r.nombre = 'Superadministrador'
ON DUPLICATE KEY UPDATE idrol = VALUES(idrol);

-- Los dos servicios exigen sesion. El servlet ademas comprueba el rol por si mismo:
-- SEGURIDADFILTROMODO esta en LOG, asi que confiarse del filtro dejaria entrar a
-- cualquiera con sesion a revocar sesiones ajenas.
INSERT INTO pizzaamericana.servicio_acceso (patron_url, clase, modo, riesgo, nota) VALUES
 ('/ConsultarTokensApp','SESION','LOG','medio','Pantalla Sesiones de las Apps. Comprueba el rol Superadministrador por si misma.'),
 ('/RevocarTokenApp','SESION','LOG','alto','Revoca el token de una app. Solo POST y solo Superadministrador.')
ON DUPLICATE KEY UPDATE clase=VALUES(clase), riesgo=VALUES(riesgo), nota=VALUES(nota);
