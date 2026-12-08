-- 8-dic-2026. Comparacion del monto en el webhook de Wompi (ObtenerRespuestaWompi).
-- (El nombre del archivo dice "quitar_mrtamal" porque la primera version borraba Mr. Tamal. Se descarto el
--  mismo dia: Mr. Tamal SI se usa. Lo de Mr. Tamal quedo en 2026_12_08_02_mrtamal_seguridad.sql.)
--
-- El webhook compara lo que Wompi reporta pagado con lo que vale el pedido del link, antes de marcarlo
-- pagado. Escribe en catalina.out una linea por pago:
--    WOMPIMONTO|fecha|IGUAL|MENOR|MAYOR|MONEDA_DISTINTA|link=...|pagado=...|esperado=...|modo=...
-- MENOR y MONEDA_DISTINTA avisan por correo a la lista REPORTEVIRTUALSINPAGO.
-- Medido del 1-sep al 7-dic-2026: 12.154 pagos con pedido, solo 2 con monto distinto.
--
-- Pasos:
--   a. Correr este script: deja el modo en LOG (avisa pero marca el pago igual, como hoy).
--   b. Mirar unos dias:  grep 'WOMPIMONTO|' /opt/tomcat/logs/catalina.out | grep -v '|IGUAL|'
--   c. Para que un pago MENOR no se marque pagado:
--        UPDATE general.parametros SET valortexto = 'ENFORCE' WHERE valorparametro = 'WOMPIMONTOMODO';
--      Volver atras es poner otra vez 'LOG'.
-- Idempotente. CORRIDO el 2026-12-08.

INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'WOMPIMONTOMODO', 'LOG' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'WOMPIMONTOMODO');

SELECT valorparametro, valortexto FROM general.parametros WHERE valorparametro = 'WOMPIMONTOMODO';
