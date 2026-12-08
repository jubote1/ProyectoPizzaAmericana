-- 8-dic-2026. Parametros de seguridad de servicios (segunda tanda). CORRIDO el 2026-12-08.
--
-- SESIONLOGINMINUTOS (valornumerico): cuanto dura sin actividad la sesion de quien entra al central.
--   Antes 20 minutos fijos en GetIngresarAplicacion. Con 600 (un turno) se puede empezar a exigir sesion a
--   los servicios sin que a la gente se le caiga la pantalla. Cada llamada renueva la sesion. Tope 1440.
--
-- CUENTACORREOMRTAMAL / CLAVECORREOMRTAMAL (valortexto): el correo con que se avisan los pagos de Mr. Tamal.
--   Estaban escritos en PedidoMrTamalCtrl. La clave se copio del codigo al parametro sin mostrarla
--   (comparada por huella SHA-256). Como quedo en el historial de git, HAY QUE CAMBIARLA: crear una
--   contrasena de aplicacion nueva en esa cuenta de Gmail y ponerla asi:
--     UPDATE general.parametros SET valortexto = '<la nueva>' WHERE valorparametro = 'CLAVECORREOMRTAMAL';
--   (No van en la lista blanca de GetParametro: no se pueden leer desde el navegador.)
-- Idempotente.

INSERT INTO general.parametros (valorparametro, valornumerico)
SELECT 'SESIONLOGINMINUTOS', 600 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'SESIONLOGINMINUTOS');

INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'CUENTACORREOMRTAMAL', 'mrtamalwompi@gmail.com' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'CUENTACORREOMRTAMAL');

-- La clave NO se escribe aqui. Si este script se corre en una base sin ella, queda vacia y hay que ponerla
-- con el UPDATE de arriba (sin clave, el correo de Mr. Tamal no sale; el pago se registra igual).
INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'CLAVECORREOMRTAMAL', '' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'CLAVECORREOMRTAMAL');

SELECT valorparametro, valornumerico, IF(valorparametro = 'CLAVECORREOMRTAMAL', IF(LENGTH(valortexto) > 0, 'CON CLAVE', 'VACIA'), valortexto) valor
  FROM general.parametros WHERE valorparametro IN ('SESIONLOGINMINUTOS', 'CUENTACORREOMRTAMAL', 'CLAVECORREOMRTAMAL');
