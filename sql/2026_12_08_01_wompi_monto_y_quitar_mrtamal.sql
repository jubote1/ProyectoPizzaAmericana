-- 8-dic-2026. Dos cambios de seguridad del webhook de Wompi.
--
-- 1) COMPARACION DEL MONTO. El webhook (ObtenerRespuestaWompi) ahora compara lo que Wompi reporta pagado con
--    lo que vale el pedido del link, antes de marcarlo pagado. Escribe en catalina.out una linea por pago:
--       WOMPIMONTO|fecha|IGUAL|MENOR|MAYOR|MONEDA_DISTINTA|link=...|pagado=...|esperado=...|modo=...
--    MENOR y MONEDA_DISTINTA avisan por correo a la lista REPORTEVIRTUALSINPAGO.
--    Medido del 1-sep al 7-dic-2026: 12.154 pagos con pedido, solo 2 con monto distinto.
--
--    Pasos:
--      a. Correr este script: deja el modo en LOG (avisa pero marca el pago igual, como hoy).
--      b. Mirar unos dias:  grep 'WOMPIMONTO|' /opt/tomcat/logs/catalina.out | grep -v '|IGUAL|'
--      c. Para que un pago MENOR no se marque pagado:
--           UPDATE general.parametros SET valortexto = 'ENFORCE' WHERE valorparametro = 'WOMPIMONTOMODO';
--         Volver atras es poner otra vez 'LOG'.
--
-- 2) SE QUITA MR. TAMAL. Era un servicio prestado a otra marca que ya no se usa. Se borraron los servlets
--    /TratarPedidoMrTamalKuno y /ObtenerRespuestaWompiMrTamal (este ultimo recibia pagos sin firma).
--    Sus dos tablas guardan las llaves de Wompi de las 8 cuentas de esa marca y los links generados.
--    ATENCION: los DROP no se pueden deshacer. Correrlos solo despues de desplegar el codigo nuevo
--    (el codigo viejo las lee).

-- 1) Parametro del monto. Idempotente: no pisa un valor que ya exista.
INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'WOMPIMONTOMODO', 'LOG' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'WOMPIMONTOMODO');

-- 2) Mr. Tamal
DELETE FROM pizzaamericana.servicio_acceso
 WHERE patron_url IN ('/TratarPedidoMrTamalKuno', '/ObtenerRespuestaWompiMrTamal');

DROP TABLE IF EXISTS pizzaamericana.tienda_franquicia_wompi;
DROP TABLE IF EXISTS pizzaamericana.pedido_link_wompi;

-- VERIFICACION
SELECT valorparametro, valortexto FROM general.parametros WHERE valorparametro = 'WOMPIMONTOMODO';
SELECT COUNT(*) AS tablas_mrtamal_que_quedan FROM information_schema.tables
 WHERE table_schema = 'pizzaamericana' AND table_name IN ('tienda_franquicia_wompi', 'pedido_link_wompi');
