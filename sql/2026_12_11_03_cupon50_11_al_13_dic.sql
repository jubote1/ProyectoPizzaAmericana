-- ===========================================================================
-- Cupon 50% de recuperacion - VIERNES 11, SABADO 12 y DOMINGO 13 de diciembre
-- hasta las 6 de la tarde, SOLO PUNTO DE VENTA.
--
-- Se reusa la oferta 61 (CUPON 50% RECUPERACION - 25 ANOS), que es la unica
-- oferta del cupon del 50% desde el 14-nov-2026. No se crea una oferta nueva:
-- asi la medicion historica del cupon sigue junta por idoferta, y cada campana
-- se separa sola por idenvio en oferta_cliente.
--
-- Lo que cambia frente a la corrida del 8-dic:
--   * dias_caducidad 1 -> 2. La caducidad se calcula en la emision como
--     hoy + dias_caducidad y es INCLUSIVA hasta el final del dia, asi que un
--     codigo emitido el viernes 11 vence el domingo 13 y sirve los tres dias.
--   * fecha_desde / fecha_hasta al rango de la promo (gobiernan el codigo
--     abierto; el codigo por persona se cierra con su fecha_caducidad).
--   * nombre de la oferta.
-- Lo que se queda igual: 50%, minimo $40.000, tope $30.000, 1 uso por cliente,
-- controla_hora S de 12 a 18 (sirve de 12:00 a 17:59), canales 'M' = solo
-- mostrador, habilitado 'S', acumula_promocion 'N'.
--
-- OJO: si se manda una segunda tanda el SABADO o el DOMINGO, esos codigos
-- duran un dia de mas. Cerrarlos con la sentencia de la seccion 4.
-- ===========================================================================

-- 1. Respaldo -----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pizzaamericana.bak_oferta_20261211 AS
  SELECT * FROM pizzaamericana.oferta WHERE 1 = 0;

INSERT INTO pizzaamericana.bak_oferta_20261211
  SELECT * FROM pizzaamericana.oferta
   WHERE idoferta = 61
     AND NOT EXISTS (SELECT 1 FROM (SELECT * FROM pizzaamericana.bak_oferta_20261211) b
                      WHERE b.idoferta = 61);

-- 2. La oferta 61 queda para el 11, 12 y 13 de diciembre ----------------------
UPDATE pizzaamericana.oferta
   SET nombre_oferta  = 'CUPON 50% 25 ANOS - VIE 11 A DOM 13 DIC (HASTA LAS 6, PUNTO DE VENTA)',
       dias_caducidad = 2,
       tipo_caducidad = 'P',
       controla_hora  = 'S',
       hora_inicio    = 12,
       hora_fin       = 18,
       fecha_desde    = '2026-12-11',
       fecha_hasta    = '2026-12-13',
       codigo_general = '',
       canales        = 'M',
       habilitado     = 'S'
 WHERE idoferta = 61;

-- 3. Comprobacion -------------------------------------------------------------
SELECT idoferta, nombre_oferta, descuento_fijo_porcentaje pct, monto_minimo, tope_descuento,
       max_usos_cliente, dias_caducidad, controla_hora, hora_inicio, hora_fin,
       fecha_desde, fecha_hasta, canales, habilitado, acumula_promocion,
       CASE WHEN dias_caducidad = 2 AND hora_fin = 18 AND canales = 'M'
             AND habilitado = 'S' AND codigo_general = ''
            THEN 'OK' ELSE 'REVISAR' END estado
  FROM pizzaamericana.oferta WHERE idoferta = 61;

-- Codigos vivos de corridas anteriores (debe dar 0 antes de enviar):
SELECT COUNT(*) codigos_viejos_vivos
  FROM pizzaamericana.oferta_cliente
 WHERE idoferta = 61 AND utilizada = 'N' AND IFNULL(anulada,'N') = 'N'
   AND fecha_caducidad >= CURDATE();

-- 4. Si sale una segunda tanda el 12 o el 13, cerrar sus codigos el domingo ---
-- UPDATE pizzaamericana.oferta_cliente
--    SET fecha_caducidad = '2026-12-13'
--  WHERE idoferta = 61 AND fecha_caducidad > '2026-12-13';

-- 5. Reversa ------------------------------------------------------------------
-- UPDATE pizzaamericana.oferta o
--   JOIN pizzaamericana.bak_oferta_20261211 b ON b.idoferta = o.idoferta
--    SET o.nombre_oferta = b.nombre_oferta, o.dias_caducidad = b.dias_caducidad,
--        o.controla_hora = b.controla_hora, o.hora_inicio = b.hora_inicio,
--        o.hora_fin = b.hora_fin, o.fecha_desde = b.fecha_desde,
--        o.fecha_hasta = b.fecha_hasta, o.codigo_general = b.codigo_general,
--        o.canales = b.canales, o.habilitado = b.habilitado
--  WHERE o.idoferta = 61;

-- 6. Para APAGAR el cupon antes de tiempo ------------------------------------
-- UPDATE pizzaamericana.oferta SET habilitado = 'N' WHERE idoferta = 61;
-- UPDATE pizzaamericana.oferta_cliente SET anulada = 'S'
--  WHERE idoferta = 61 AND utilizada = 'N' AND fecha_caducidad >= CURDATE();
