-- =====================================================================
-- Las 4 Estaciones (623): precio $62.900, pregunta propia para la
-- pizzeta 3 y gaseosa opcional. 17-dic-2026. Corre en pos_central y en
-- las 11 tiendas (la Bodega NO). Idempotente.
--
--   1. Precio de $59.900 a $62.900.
--   2. La pizzeta 3 usa la pregunta nueva 68 (copia de la 67). Antes las
--      pizzetas 2 y 3 compartian la 67 y el tomador nuevo no distingue
--      dos preguntas con el mismo id en un mismo producto.
--   3. Gaseosa opcional: se cuelga la pregunta 10 ("Gaseosa 1.5") como
--      5.a pregunta. Esa pregunta cobra precio2 = $6.000 y trae la opcion
--      "No desea Gaseosa" ($0).
-- Reversa al final (comentada). Respaldos en bak_4e_20261217_*.
-- =====================================================================
CREATE TABLE IF NOT EXISTS pos_central.bak_4e_20261217_producto AS
  SELECT * FROM pos_central.producto WHERE idproducto = 623;
CREATE TABLE IF NOT EXISTS pos_central.bak_4e_20261217_pregunta AS
  SELECT * FROM pos_central.pregunta WHERE idpregunta IN (65,66,67);

UPDATE pos_central.producto SET precio1 = 62900
 WHERE idproducto = 623 AND precio1 = 59900;

INSERT INTO pos_central.pregunta
       (idpregunta, titulopregunta, obliga_eleccion, numero_minimo_eleccion,
        numero_maximo_eleccion, estado, permite_dividir, descripcion)
SELECT 68, 'Pizzeta 3 (sin pepperoni)', obliga_eleccion, numero_minimo_eleccion,
       numero_maximo_eleccion, estado, permite_dividir, descripcion
  FROM pos_central.pregunta WHERE idpregunta = 67
   AND NOT EXISTS (SELECT 1 FROM pos_central.pregunta WHERE idpregunta = 68);

INSERT INTO pos_central.eleccion_forzada (idpregunta, idproducto, precio, estado)
SELECT 68, e.idproducto, e.precio, e.estado
  FROM pos_central.eleccion_forzada e
 WHERE e.idpregunta = 67
   AND NOT EXISTS (SELECT 1 FROM pos_central.eleccion_forzada x
                    WHERE x.idpregunta = 68 AND x.idproducto = e.idproducto);

UPDATE pos_central.pregunta SET titulopregunta = 'Pizzeta 2 (sin pepperoni)'
 WHERE idpregunta = 67 AND titulopregunta = 'Pizzeta 2 y 3 (sin pepperoni)';

UPDATE pos_central.producto SET idpreguntaforzada3 = 68
 WHERE idproducto = 623 AND idpreguntaforzada3 = 67;
UPDATE pos_central.producto SET idpreguntaforzada5 = 10
 WHERE idproducto = 623 AND idpreguntaforzada5 = 0;

-- Comprobacion
SELECT p.precio1 precio,
       CONCAT_WS('-', p.idpreguntaforzada1, p.idpreguntaforzada2, p.idpreguntaforzada3,
                      p.idpreguntaforzada4, p.idpreguntaforzada5) preguntas,
       (SELECT COUNT(*) FROM pos_central.eleccion_forzada WHERE idpregunta = 67) op67,
       (SELECT COUNT(*) FROM pos_central.eleccion_forzada WHERE idpregunta = 68) op68,
       (SELECT COUNT(*) FROM pos_central.eleccion_forzada WHERE idpregunta = 68
           AND idproducto IN (389,409,401,402,405,406,408,410,620)) prohibidas68
  FROM pos_central.producto p WHERE p.idproducto = 623;

-- Reversa:
-- UPDATE pos_central.producto SET precio1 = 59900, idpreguntaforzada3 = 67, idpreguntaforzada5 = 0 WHERE idproducto = 623;
-- UPDATE pos_central.pregunta SET titulopregunta = 'Pizzeta 2 y 3 (sin pepperoni)' WHERE idpregunta = 67;
-- DELETE FROM pos_central.eleccion_forzada WHERE idpregunta = 68;
-- DELETE FROM pos_central.pregunta WHERE idpregunta = 68;
