-- =====================================================================
-- Las 4 Estaciones (producto 623): precio, costo y reglas de sabores
-- 11-dic-2026. Pedido por Juan David.
--
-- QUE CAMBIA
--   1. Precio de $65.000 a $59.900.
--   2. Formulacion: el separador de carton pasa de 1 a 2 ($300 c/u).
--   3. The Works (389) y Con Todo (409) salen de Las 4 Estaciones.
--   4. Los sabores con pepperoni solo se pueden pedir en la PRIMERA
--      estacion, para que de una pizza salga maximo una pizzeta con
--      pepperoni. Son siete y cuatro no lo dicen en el nombre:
--         401 Peperoni y Queso   408 Pepperoni Champinon
--         406 Pepperoni Chic     620 Pinaronni
--         402 American MEX (25 g) 405 Super (22 g) 410 Delizia (22 g)
--
-- COMO SE HACE
--   Hoy las tres estaciones usan LA MISMA pregunta 65, asi que no se
--   puede quitar un sabor de la segunda sin quitarlo de la primera. Se
--   parte en dos: la 65 queda para la estacion 1 (28 sabores) y nace la
--   67 para las estaciones 2 y 3 (21 sabores). La 4a estacion sigue con
--   la 66 (deditos o madurito).
--
--   Las opciones se BORRAN, no se apagan con estado = 0. El Contact
--   Center si filtra estado = 1 (CatalogoPos, MotorCatalogo) pero el POS
--   de la tienda NO: VentProEleccionForzada dibuja todas las filas que
--   le devuelve EleccionForzadaDAO, que no mira estado. Apagarlas
--   dejaria el sabor escondido en el Contact y visible en la tienda.
--
-- OJO: el recargo NO se cobra en este producto y se deja asi a proposito.
--   Las demas preguntas de sabor cobran la columna precio10 (el recargo);
--   la 65 cobra precio1, que esta en cero para los 30 sabores. La 67 se
--   crea igual. Los $59.900 cubren cualquier sabor permitido.
--
-- La formulacion vive solo en el central: las tiendas no tienen las
--   tablas insumo ni producto_insumo.
--
-- COMO SE DESHACE
--   Las copias quedan en pos_central.bak_4estaciones_20261211_eleccion,
--   bak_4estaciones_20261211_producto e
--   inventarioamericana.bak_4estaciones_20261211_insumo. La reversa esta
--   al final, comentada.
--
-- Gemelo de tiendas: ProyectoTiendaAmericanaCliente/sql/
--   2026_12_11_01_cuatro_estaciones_reglas_tienda.sql (11 tiendas; la
--   Bodega no tiene el producto 623).
-- =====================================================================

-- ---------- 0. Respaldos ----------
CREATE TABLE IF NOT EXISTS pos_central.bak_4estaciones_20261211_eleccion AS
  SELECT * FROM pos_central.eleccion_forzada WHERE idpregunta IN (65,66,67);

CREATE TABLE IF NOT EXISTS pos_central.bak_4estaciones_20261211_producto AS
  SELECT * FROM pos_central.producto WHERE idproducto = 623;

CREATE TABLE IF NOT EXISTS inventarioamericana.bak_4estaciones_20261211_insumo AS
  SELECT * FROM inventarioamericana.producto_insumo WHERE idproducto = 623;

-- ---------- 1. Precio ----------
UPDATE pos_central.producto SET precio1 = 59900
 WHERE idproducto = 623 AND precio1 = 65000;

-- ---------- 2. Formulacion: dos separadores ----------
UPDATE inventarioamericana.producto_insumo SET cantidad = 2, actualizado_en = NOW()
 WHERE idproducto = 623 AND iditem = 155 AND cantidad = 1;

-- ---------- 3. Fuera The Works y Con Todo ----------
DELETE FROM pos_central.eleccion_forzada
 WHERE idpregunta = 65 AND idproducto IN (389, 409);

-- ---------- 4. La pregunta de las estaciones 2 y 3 ----------
INSERT INTO pos_central.pregunta
       (idpregunta, titulopregunta, obliga_eleccion, numero_minimo_eleccion,
        numero_maximo_eleccion, estado, permite_dividir, descripcion)
SELECT 67, 'Pizzeta 2 y 3 (sin pepperoni)', 1, 0, 1, 1, 2,
       'Que especialidad desea la Pizzeta?'
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.pregunta WHERE idpregunta = 67);

-- Los 21 sabores permitidos en la 2a y la 3a: los 28 que quedan en la 65
-- menos los siete con pepperoni.
INSERT INTO pos_central.eleccion_forzada (idpregunta, idproducto, precio, estado)
SELECT 67, v.idproducto, 'precio1', 1
  FROM (SELECT 384 idproducto UNION ALL SELECT 385 UNION ALL SELECT 386 UNION ALL
        SELECT 387 UNION ALL SELECT 388 UNION ALL SELECT 390 UNION ALL
        SELECT 391 UNION ALL SELECT 392 UNION ALL SELECT 393 UNION ALL
        SELECT 394 UNION ALL SELECT 395 UNION ALL SELECT 396 UNION ALL
        SELECT 397 UNION ALL SELECT 398 UNION ALL SELECT 399 UNION ALL
        SELECT 400 UNION ALL SELECT 403 UNION ALL SELECT 404 UNION ALL
        SELECT 407 UNION ALL SELECT 588 UNION ALL SELECT 600) v
 WHERE NOT EXISTS (SELECT 1 FROM pos_central.eleccion_forzada e
                    WHERE e.idpregunta = 67 AND e.idproducto = v.idproducto);

-- ---------- 5. Colgar la pregunta nueva en las estaciones 2 y 3 ----------
UPDATE pos_central.producto
   SET idpreguntaforzada2 = 67, idpreguntaforzada3 = 67
 WHERE idproducto = 623 AND idpreguntaforzada2 = 65 AND idpreguntaforzada3 = 65;

-- ---------- 6. Comprobacion ----------
SELECT 'precio' concepto, CAST(precio1 AS CHAR) valor FROM pos_central.producto WHERE idproducto = 623
UNION ALL
SELECT 'preguntas 1-2-3-4',
       CONCAT_WS('-', idpreguntaforzada1, idpreguntaforzada2, idpreguntaforzada3, idpreguntaforzada4)
  FROM pos_central.producto WHERE idproducto = 623
UNION ALL
SELECT 'separadores', CAST(cantidad AS CHAR) FROM inventarioamericana.producto_insumo
 WHERE idproducto = 623 AND iditem = 155
UNION ALL
SELECT 'opciones pregunta 65 (debe dar 28)', CAST(COUNT(*) AS CHAR) FROM pos_central.eleccion_forzada WHERE idpregunta = 65
UNION ALL
SELECT 'opciones pregunta 67 (debe dar 21)', CAST(COUNT(*) AS CHAR) FROM pos_central.eleccion_forzada WHERE idpregunta = 67
UNION ALL
SELECT 'pepperoni colado en la 67 (debe dar 0)', CAST(COUNT(*) AS CHAR) FROM pos_central.eleccion_forzada
 WHERE idpregunta = 67 AND idproducto IN (401,402,405,406,408,410,620)
UNION ALL
SELECT 'works o con todo colados (debe dar 0)', CAST(COUNT(*) AS CHAR) FROM pos_central.eleccion_forzada
 WHERE idpregunta IN (65,67) AND idproducto IN (389,409);

-- ---------- Reversa ----------
-- UPDATE pos_central.producto SET precio1 = 65000, idpreguntaforzada2 = 65,
--        idpreguntaforzada3 = 65 WHERE idproducto = 623;
-- UPDATE inventarioamericana.producto_insumo SET cantidad = 1
--  WHERE idproducto = 623 AND iditem = 155;
-- DELETE FROM pos_central.eleccion_forzada WHERE idpregunta = 67;
-- DELETE FROM pos_central.pregunta WHERE idpregunta = 67;
-- INSERT INTO pos_central.eleccion_forzada (idpregunta, idproducto, precio, estado)
--   SELECT idpregunta, idproducto, precio, estado
--     FROM pos_central.bak_4estaciones_20261211_eleccion
--    WHERE idpregunta = 65 AND idproducto IN (389,409);
