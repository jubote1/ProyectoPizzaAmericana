-- ---------------------------------------------------------------------------------------
-- Umbral del informe diario de novedades de plataforma
-- ---------------------------------------------------------------------------------------
--
-- QUE HACE
-- Define a partir de cuantas novedades del dia (pedidos de DiDi/Rappi que la tienda tuvo que
-- avanzar a mano) vale la pena mandar el correo.
--
-- POR QUE EXISTE
-- Antes el POS mandaba UN CORREO POR CADA PEDIDO, de noche al cierre. Un correo que llega
-- siempre deja de leerse, y ademas no decia lo unico que importa: si el pedido quedo bien en
-- la plataforma o si quedo cancelado. Ese correo se quito.
--
-- Ahora el informe de Servicios (ReporteControlDidiDesechos) decide solo:
--   * Si hay AL MENOS UN pedido cancelado en la plataforma y cobrado en la tienda, manda
--     correo siempre, sin importar este umbral: eso es plata por conciliar.
--   * Si no hay ninguno asi, solo manda correo cuando el total de novedades llega a este
--     numero. Por debajo, se queda callado y lo deja anotado en el log.
--
-- COMO ELEGIR EL VALOR
-- Con lo medido en noviembre de 2026 (una tienda sola daba 22 novedades en 14 dias, o sea
-- 1 o 2 por dia), 5 deja pasar el ruido normal y avisa cuando un dia se sale de lo comun.
-- Si llega a quedar muy ruidoso, subirlo; si se quiere ver todo, bajarlo a 1.
--
-- Si no existe la fila, el programa usa 5 por su cuenta, asi que esta migracion solo hace
-- explicito el valor para poder cambiarlo sin tocar codigo.
--
-- Donde: base general del central. Corre sola y se puede repetir sin dano.
-- ---------------------------------------------------------------------------------------

INSERT INTO general.parametros (valorparametro, valornumerico, valortexto)
VALUES ('UMBRALNOVEDADESPLATAFORMA', 5, 'Minimo de novedades de plataforma en el dia para enviar el correo. Los pedidos cancelados en la plataforma se avisan siempre, aunque no se llegue a este numero.')
ON DUPLICATE KEY UPDATE valornumerico = VALUES(valornumerico);

SELECT valorparametro, valornumerico FROM general.parametros
 WHERE valorparametro = 'UMBRALNOVEDADESPLATAFORMA';
