-- =====================================================================
-- Las 4 Estaciones en el MODELO VIEJO (tienda virtual por el camino
-- tradicional y contact center viejo). 17-dic-2026. Productos de tienda:
--   626 Pizzeta 4 Estaciones CONTACT   $19.000 (x3 en el pedido)
--   627 Deditos 4 Estaciones CONTACT   $ 5.900 (acompanante)
--   628 Madurito 4 Estaciones CONTACT  $ 5.900 (acompanante)
-- 3 x 19.000 + 5.900 = 62.900. Corre en pos_central y en las 11 tiendas.
-- Idempotente. Los productos nacen sin menu y sin horario: no aparecen
-- en el POS; solo reciben lineas que manda el central.
-- Formula (item_inventario_x_producto):
--   626: 1 x Masa Pequena Precocida (154)
--   627: formula de 624 (deditos) + Caja XL (34) + 2 x Separador (155)
--   628: formula de 625 (madurito) + Caja XL (34) + 2 x Separador (155)
-- Lo de 623 sigue igual: 3 x 154, 1 x 34, 2 x 155 -> mismo consumo total.
-- =====================================================================

-- 626 desde 443
USE pos_central;
DROP TEMPORARY TABLE IF EXISTS tmp_p;
CREATE TEMPORARY TABLE tmp_p AS SELECT * FROM pos_central.producto WHERE idproducto = 443;
UPDATE tmp_p SET idproducto = 626, descripcion = 'Pizzeta 4 Estaciones CONTACT',
       descripcion_corta = 'PZ 4 Estaciones', impresion = 'Pizzeta 4 Estaciones',
       textoboton = 'Pizzeta 4 Estaciones', precio1 = 19000;
INSERT INTO pos_central.producto SELECT * FROM tmp_p
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.producto WHERE idproducto = 626);

-- 627 desde 624
DROP TEMPORARY TABLE IF EXISTS tmp_p;
CREATE TEMPORARY TABLE tmp_p AS SELECT * FROM pos_central.producto WHERE idproducto = 624;
UPDATE tmp_p SET idproducto = 627, descripcion = 'Deditos 4 Estaciones CONTACT',
       descripcion_corta = 'Deditos 4 Est', impresion = 'Deditos 4 Estaciones',
       textoboton = 'Deditos 4 Estaciones', precio1 = 5900;
INSERT INTO pos_central.producto SELECT * FROM tmp_p
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.producto WHERE idproducto = 627);

-- 628 desde 625
DROP TEMPORARY TABLE IF EXISTS tmp_p;
CREATE TEMPORARY TABLE tmp_p AS SELECT * FROM pos_central.producto WHERE idproducto = 625;
UPDATE tmp_p SET idproducto = 628, descripcion = 'Madurito 4 Estaciones CONTACT',
       descripcion_corta = 'Madurito 4 Est', impresion = 'Madurito 4 Estaciones',
       textoboton = 'Madurito 4 Estaciones', precio1 = 5900;
INSERT INTO pos_central.producto SELECT * FROM tmp_p
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.producto WHERE idproducto = 628);
DROP TEMPORARY TABLE IF EXISTS tmp_p;

-- Impuesto igual al del producto de origen
INSERT INTO pos_central.impuesto_x_producto (idproducto, idimpuesto)
SELECT n.nuevo, i.idimpuesto
  FROM pos_central.impuesto_x_producto i
  JOIN (SELECT 443 viejo, 626 nuevo UNION ALL SELECT 624, 627 UNION ALL SELECT 625, 628) n
    ON n.viejo = i.idproducto
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.impuesto_x_producto x WHERE x.idproducto = n.nuevo);

-- Formulas
INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT 154, 626, 1 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 626);

INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT f.iditem, 627, f.cantidad FROM pos_central.item_inventario_x_producto f
 WHERE f.idproducto = 624
   AND NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 627);
INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT 34, 627, 1 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 627 AND iditem = 34);
INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT 155, 627, 2 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 627 AND iditem = 155);

INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT f.iditem, 628, f.cantidad FROM pos_central.item_inventario_x_producto f
 WHERE f.idproducto = 625
   AND NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 628);
INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT 34, 628, 1 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 628 AND iditem = 34);
INSERT INTO pos_central.item_inventario_x_producto (iditem, idproducto, cantidad)
SELECT 155, 628, 2 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.item_inventario_x_producto WHERE idproducto = 628 AND iditem = 155);

-- Comprobacion
SELECT (SELECT COUNT(*) FROM pos_central.producto WHERE idproducto IN (626,627,628)) productos,
       (SELECT GROUP_CONCAT(precio1 ORDER BY idproducto) FROM pos_central.producto WHERE idproducto IN (626,627,628)) precios,
       (SELECT COUNT(*) FROM pos_central.impuesto_x_producto WHERE idproducto IN (626,627,628)) impuestos,
       (SELECT GROUP_CONCAT(CONCAT(idproducto,':',iditem,'x',cantidad) ORDER BY idproducto,iditem)
          FROM pos_central.item_inventario_x_producto WHERE idproducto IN (626,627,628)) formulas;

-- Reversa:
-- DELETE FROM pos_central.item_inventario_x_producto WHERE idproducto IN (626,627,628);
-- DELETE FROM pos_central.impuesto_x_producto WHERE idproducto IN (626,627,628);
-- DELETE FROM pos_central.producto WHERE idproducto IN (626,627,628);
