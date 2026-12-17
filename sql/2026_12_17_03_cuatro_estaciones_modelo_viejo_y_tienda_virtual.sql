-- =====================================================================
-- Las 4 Estaciones: lado CENTRAL del modelo viejo y de la tienda virtual.
-- 17-dic-2026. Aplica en pizzaamericana e inventarioamericana.
-- Complementa 2026_12_17_01 (precio y preguntas, en pos_central) y los
-- productos 626/627/628 de las tiendas.
--
-- MODELO VIEJO: el combo viaja partido en 3 pizzetas + 1 acompanante:
--   producto viejo 411 "Pizzeta 4 Estaciones" + excepcion 65 ($19.000)
--        -> tienda 626. Se usa un producto propio (y no la Pizzeta 9)
--        para que NO le caigan los recargos de especialidad_excepcion
--        (Con Todo +8.000, The Works +5.000, pepperoni +2.000, Americana
--        Premium +2.500): el combo no cobra recargo.
--   producto viejo 409 "Deditos 4 Estaciones"  $5.900 -> tienda 627
--   producto viejo 410 "Madurito 4 Estaciones" $5.900 -> tienda 628
--   3 x 19.000 + 5.900 = 62.900. Gaseosa opcional: +6.000.
-- Todo nace APAGADO (habilitado = 'N') para el tomador viejo; la tienda
-- virtual no mira ese campo. Se prenden el dia del lanzamiento.
-- Idempotente. Reversa al final.
-- =====================================================================
USE pizzaamericana;

-- ---------- 1. Productos viejos ----------
DROP TEMPORARY TABLE IF EXISTS tmp_pv;
CREATE TEMPORARY TABLE tmp_pv AS SELECT * FROM producto WHERE idproducto = 9;
UPDATE tmp_pv SET idproducto = 411, nombre = 'Pizza PZ 4 Estaciones',
       descripcion = 'Pizzeta 4 Estaciones', preciogeneral = 19000, habilitado = 'N';
INSERT INTO producto SELECT * FROM tmp_pv WHERE NOT EXISTS (SELECT 1 FROM producto WHERE idproducto = 411);

DROP TEMPORARY TABLE IF EXISTS tmp_pv;
CREATE TEMPORARY TABLE tmp_pv AS SELECT * FROM producto WHERE idproducto = 294;
UPDATE tmp_pv SET idproducto = 409, nombre = 'Deditos 4 Estaciones',
       descripcion = 'Deditos 4 Estaciones', preciogeneral = 5900, habilitado = 'N';
INSERT INTO producto SELECT * FROM tmp_pv WHERE NOT EXISTS (SELECT 1 FROM producto WHERE idproducto = 409);

DROP TEMPORARY TABLE IF EXISTS tmp_pv;
CREATE TEMPORARY TABLE tmp_pv AS SELECT * FROM producto WHERE idproducto = 294;
UPDATE tmp_pv SET idproducto = 410, nombre = 'Madurito 4 Estaciones',
       descripcion = 'Madurito 4 Estaciones', preciogeneral = 5900, habilitado = 'N';
INSERT INTO producto SELECT * FROM tmp_pv WHERE NOT EXISTS (SELECT 1 FROM producto WHERE idproducto = 410);
DROP TEMPORARY TABLE IF EXISTS tmp_pv;

-- ---------- 2. Excepcion de precio 65 ----------
DROP TEMPORARY TABLE IF EXISTS tmp_ex;
CREATE TEMPORARY TABLE tmp_ex AS SELECT * FROM excepcion_precio WHERE idexcepcion = 26;
UPDATE tmp_ex SET idexcepcion = 65, idproducto = 411, precio = 19000, precio_puntos = 0,
       descripcion = 'PZ 4 Estaciones', incluye_liquido = 'N', idtipoliquido = 0,
       controla_especialidades = 'S', partiradiciones = 'S', habilitado = 'N',
       hora_inicial = '00:00', hora_final = '23:59',
       lunes = 'S', martes = 'S', miercoles = 'S', jueves = 'S', viernes = 'S', sabado = 'S', domingo = 'S',
       oferta_abierta = 'S', maneja_oferta = 'N', id_producto_depende = 0;
INSERT INTO excepcion_precio SELECT * FROM tmp_ex WHERE NOT EXISTS (SELECT 1 FROM excepcion_precio WHERE idexcepcion = 65);
DROP TEMPORARY TABLE IF EXISTS tmp_ex;

-- ---------- 3. Homologacion hacia las tiendas (las mismas que ya tienen la excepcion 26) ----------
INSERT IGNORE INTO homologacion_producto (idproductoint, idtienda, idespecialidadint, idsabortipoliquidoint, idexcepcion, idproductoext)
SELECT 411, h.idtienda, 0, 0, 65, 626 FROM homologacion_producto h WHERE h.idproductoint = 9 AND h.idexcepcion = 26;
INSERT IGNORE INTO homologacion_producto (idproductoint, idtienda, idespecialidadint, idsabortipoliquidoint, idexcepcion, idproductoext)
SELECT 409, h.idtienda, 0, 0, 0, 627 FROM homologacion_producto h WHERE h.idproductoint = 9 AND h.idexcepcion = 26;
INSERT IGNORE INTO homologacion_producto (idproductoint, idtienda, idespecialidadint, idsabortipoliquidoint, idexcepcion, idproductoext)
SELECT 410, h.idtienda, 0, 0, 0, 628 FROM homologacion_producto h WHERE h.idproductoint = 9 AND h.idexcepcion = 26;
-- Los sabores de la pizzeta 411 se homologan igual que los de la Pizzeta 9
INSERT IGNORE INTO homologacion_producto (idproductoint, idtienda, idespecialidadint, idsabortipoliquidoint, idexcepcion, idproductoext)
SELECT 411, h.idtienda, h.idespecialidadint, h.idsabortipoliquidoint, h.idexcepcion, h.idproductoext
  FROM homologacion_producto h
 WHERE h.idproductoint = 9 AND h.idespecialidadint > 0 AND h.idsabortipoliquidoint = 0 AND h.idexcepcion = 0;

-- ---------- 4. Llaves de la tienda virtual (GloriaFood) ----------
-- EX: el item "Las 4 Estaciones" -> excepcion 65.  N: id de producto en pos_central (camino nuevo).
-- P: los dos acompanantes.  E: Pinaronni no tenia llave de mitad.
INSERT IGNORE INTO homologacion_producto_pedidovirtual (sku, tipo, idinterno) VALUES
  ('Las 4 Estaciones', 'EX', 65),
  ('Las 4 Estaciones', 'N', 623),
  ('Las 4 Estaciones Deditos', 'P', 409),
  ('Las 4 Estaciones Madurito', 'P', 410),
  ('Mitad y Mitad Piñaronni', 'E', 40),
  ('Mitad y Mitad Pinaronni', 'E', 40);

-- ---------- 5. Costeo (inventarioamericana) ----------
INSERT INTO inventarioamericana.producto_catalogo (idproducto, descripcion, tamano, tipo_producto, idtienda_origen)
SELECT v.id, v.d, v.t, v.tp, 11 FROM
  (SELECT 626 id, 'Pizzeta 4 Estaciones CONTACT' d, 'PZ' t, 'P' tp
   UNION ALL SELECT 627, 'Deditos 4 Estaciones CONTACT', 'DEDITOS', 'O'
   UNION ALL SELECT 628, 'Madurito 4 Estaciones CONTACT', 'MADURITO', 'O') v
 WHERE NOT EXISTS (SELECT 1 FROM inventarioamericana.producto_catalogo c WHERE c.idproducto = v.id);
INSERT INTO inventarioamericana.producto_insumo (idproducto, iditem, cantidad)
SELECT v.p, v.i, v.c FROM
  (SELECT 626 p, 154 i, 1 c
   UNION ALL SELECT 627, 7, 1 UNION ALL SELECT 627, 28, 90 UNION ALL SELECT 627, 70, 3.3
   UNION ALL SELECT 627, 34, 1 UNION ALL SELECT 627, 155, 2
   UNION ALL SELECT 628, 28, 60 UNION ALL SELECT 628, 78, 1
   UNION ALL SELECT 628, 34, 1 UNION ALL SELECT 628, 155, 2) v
 WHERE NOT EXISTS (SELECT 1 FROM inventarioamericana.producto_insumo x WHERE x.idproducto = v.p AND x.iditem = v.i);

-- ---------- Comprobacion ----------
SELECT (SELECT COUNT(*) FROM producto WHERE idproducto IN (409,410,411)) productos_viejos,
       (SELECT COUNT(*) FROM excepcion_precio WHERE idexcepcion = 65) excepcion,
       (SELECT COUNT(*) FROM homologacion_producto WHERE idproductoint = 411 AND idexcepcion = 65) maestro411,
       (SELECT COUNT(*) FROM homologacion_producto WHERE idproductoint = 411 AND idespecialidadint > 0) sabores411,
       (SELECT COUNT(*) FROM homologacion_producto WHERE idproductoint IN (409,410)) acomp,
       (SELECT COUNT(*) FROM homologacion_producto_pedidovirtual WHERE sku LIKE 'Las 4 Estaciones%') llaves,
       (SELECT COUNT(*) FROM inventarioamericana.producto_insumo WHERE idproducto IN (626,627,628)) receta,
       (SELECT COUNT(*) FROM inventarioamericana.producto_catalogo WHERE idproducto IN (626,627,628)) catalogo;

-- Reversa:
-- DELETE FROM homologacion_producto_pedidovirtual WHERE sku LIKE 'Las 4 Estaciones%' OR sku IN ('Mitad y Mitad Piñaronni','Mitad y Mitad Pinaronni');
-- DELETE FROM homologacion_producto WHERE idproductoint IN (409,410,411);
-- DELETE FROM excepcion_precio WHERE idexcepcion = 65;
-- DELETE FROM producto WHERE idproducto IN (409,410,411);
-- DELETE FROM inventarioamericana.producto_insumo WHERE idproducto IN (626,627,628);
-- DELETE FROM inventarioamericana.producto_catalogo WHERE idproducto IN (626,627,628);

-- Llaves 'N' (camino nuevo, ids de pos_central) de los acompanantes: se corrieron aparte el 17-dic.
INSERT IGNORE INTO homologacion_producto_pedidovirtual (sku, tipo, idinterno) VALUES
  ('Las 4 Estaciones Deditos', 'N', 624),
  ('Las 4 Estaciones Madurito', 'N', 625);

INSERT IGNORE INTO homologacion_producto_pedidovirtual (sku, tipo, idinterno) VALUES
  ('Mitad y Mitad Arma tu Pizza', 'E', 30);
