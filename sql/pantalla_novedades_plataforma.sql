-- ---------------------------------------------------------------------------------------
-- PANTALLA: NOVEDADES DE PLATAFORMA
-- 2026-11-29
--
-- QUE REGISTRA
-- La pantalla NovedadesPlataforma.html en el menu dinamico, y le da acceso a los roles que
-- la necesitan.
--
-- QUE MUESTRA LA PANTALLA
-- Los pedidos de DiDi y Rappi que la tienda tuvo que avanzar a mano, y -cuando se pide- lo
-- que dice la plataforma de cada uno. Sirve para distinguir los dos casos, que son opuestos
-- y hasta ahora se veian iguales:
--   * la plataforma lo tiene entregado y solo no nos llego el aviso  -> benigno
--   * la plataforma lo tiene CANCELADO y la tienda lo cobro          -> hay que conciliar
--
-- POR QUE EN "MONITOREO" Y NO EN "REPORTERIA"
-- Porque se mira todos los dias para actuar, no para consultar historia. El informe por
-- correo responde "que paso hoy"; esta pantalla responde "que ha venido pasando", que es lo
-- que sirve para reclamarle a la plataforma con el numero de orden en la mano.
--
-- LOS ROLES
--   2 Lider Administrativo  - es quien revisa la operacion del dia
--   6 Superadministrador    - ve todas las pantallas por definicion, pero se deja explicito
--                             para que la pantalla no dependa de esa regla
-- No se le da a Operario (1): un operario de punto de venta no concilia con las plataformas.
-- Si Contact Center (3) o Gerencia (5) lo necesitan, se agrega con la pantalla de seguridad
-- sin tocar SQL, que para eso existe.
--
-- Donde: base pizzaamericana del central. Idempotente, se puede repetir sin dano.
-- ---------------------------------------------------------------------------------------

INSERT INTO pizzaamericana.pantalla (nombre, idmodulo, url_html, orden, activo)
VALUES ('Novedades de Plataforma (DiDi y Rappi)', 3, 'NovedadesPlataforma.html', 45, 'S')
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre), idmodulo = VALUES(idmodulo),
                        orden = VALUES(orden), activo = VALUES(activo);

-- El id se busca por url_html, que es la columna UNIQUE: asi la migracion no depende de que
-- el auto_increment haya quedado en un numero u otro.
INSERT INTO pizzaamericana.rol_pantalla (idrol, idpantalla)
SELECT r.idrol, p.idpantalla
  FROM pizzaamericana.rol r
  JOIN pizzaamericana.pantalla p ON p.url_html = 'NovedadesPlataforma.html'
 WHERE r.idrol IN (2, 6)
ON DUPLICATE KEY UPDATE idrol = pizzaamericana.rol_pantalla.idrol;

-- Verificacion
SELECT p.idpantalla, p.nombre, m.nombre AS modulo, p.orden, p.activo
  FROM pizzaamericana.pantalla p
  JOIN pizzaamericana.menu_modulo m ON m.idmodulo = p.idmodulo
 WHERE p.url_html = 'NovedadesPlataforma.html';

SELECT r.idrol, r.nombre AS rol
  FROM pizzaamericana.rol_pantalla rp
  JOIN pizzaamericana.rol r ON r.idrol = rp.idrol
  JOIN pizzaamericana.pantalla p ON p.idpantalla = rp.idpantalla
 WHERE p.url_html = 'NovedadesPlataforma.html'
 ORDER BY r.idrol;
