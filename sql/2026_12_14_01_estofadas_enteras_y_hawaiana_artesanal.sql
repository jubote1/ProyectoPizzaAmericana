-- ============================================================================
-- 2026_12_14_01_estofadas_enteras_y_hawaiana_artesanal.sql
--
-- Ajustes operativos solicitados tras la revision del nuevo tomador (2026-12-13):
--   1. Estofadas (preguntas 43 MD y 44 GD): no permiten mitad y mitad.
--      Se cambia permite_dividir = 1 (de 2) en pos_central.pregunta para que
--      solo admitan un unico sabor entero.
--   2. Hawaiana vs Hawaiana Artesanal: dejar unicamente Hawaiana Artesanal
--      (585 XL, 586 GD, 587 MD, 588 PZ) en las elecciones forzadas donde
--      estaba activa Hawaiana clasica (303 XL, 330 GD, 357 MD, 384 PZ),
--      desactivando estas ultimas (estado = 0). No se borra pos_central.producto
--      para no afectar trazabilidad historica ni proyecciones de otros canales.
--
-- Idempotente: seguro de ejecutar multiples veces.
-- ============================================================================

-- 1. Estofadas: bloquear mitad y mitad a nivel de configuracion (1 = sabor entero)
UPDATE pos_central.pregunta
   SET permite_dividir = 1
 WHERE idpregunta IN (43, 44)
   AND permite_dividir <> 1;

-- 2a. Garantizar que Hawaiana Artesanal exista con estado = 1 en TODAS las
--     preguntas activas donde figuraba Hawaiana clasica (mismo campo precio).
--     Si ya existia desactivada (estado = 0), reactivarla.
UPDATE pos_central.eleccion_forzada ef_art
  JOIN (
        SELECT ef_old.idpregunta,
               CASE ef_old.idproducto
                   WHEN 303 THEN 585
                   WHEN 330 THEN 586
                   WHEN 357 THEN 587
                   WHEN 384 THEN 588
               END AS id_artesanal
          FROM pos_central.eleccion_forzada ef_old
         WHERE ef_old.idproducto IN (303, 330, 357, 384)
           AND ef_old.estado = 1
       ) src
    ON src.idpregunta = ef_art.idpregunta
   AND src.id_artesanal = ef_art.idproducto
   SET ef_art.estado = 1
 WHERE ef_art.estado <> 1;

INSERT INTO pos_central.eleccion_forzada (idpregunta, idproducto, precio, estado)
SELECT ef_old.idpregunta,
       CASE ef_old.idproducto
           WHEN 303 THEN 585
           WHEN 330 THEN 586
           WHEN 357 THEN 587
           WHEN 384 THEN 588
       END AS id_artesanal,
       ef_old.precio,
       1 AS estado
  FROM pos_central.eleccion_forzada ef_old
 WHERE ef_old.idproducto IN (303, 330, 357, 384)
   AND ef_old.estado = 1
   AND NOT EXISTS (
       SELECT 1
         FROM pos_central.eleccion_forzada ef_chk
        WHERE ef_chk.idpregunta = ef_old.idpregunta
          AND ef_chk.idproducto = CASE ef_old.idproducto
                                      WHEN 303 THEN 585
                                      WHEN 330 THEN 586
                                      WHEN 357 THEN 587
                                      WHEN 384 THEN 588
                                  END
   );

-- 2b. Desactivar Hawaiana clasica (303, 330, 357, 384) en pos_central.eleccion_forzada
UPDATE pos_central.eleccion_forzada
   SET estado = 0
 WHERE idproducto IN (303, 330, 357, 384)
   AND estado = 1;

-- Comprobaciones:
SELECT idpregunta, titulopregunta, descripcion, permite_dividir, numero_maximo_eleccion
  FROM pos_central.pregunta
 WHERE idpregunta IN (43, 44);

SELECT ef.idpregunta, pr.descripcion AS pregunta,
       SUM(CASE WHEN ef.idproducto IN (303,330,357,384) AND ef.estado = 1 THEN 1 ELSE 0 END) AS hawaiana_clasica_activa,
       SUM(CASE WHEN ef.idproducto IN (585,586,587,588) AND ef.estado = 1 THEN 1 ELSE 0 END) AS hawaiana_artesanal_activa
  FROM pos_central.eleccion_forzada ef
  JOIN pos_central.pregunta pr ON pr.idpregunta = ef.idpregunta
 WHERE ef.idproducto IN (303,330,357,384,585,586,587,588)
 GROUP BY ef.idpregunta, pr.descripcion
 ORDER BY ef.idpregunta;
