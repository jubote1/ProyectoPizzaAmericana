-- Wompi: verificacion de la firma de los eventos (webhook ObtenerRespuestaWompi).
--
-- Hasta hoy el servicio marcaba un pedido como PAGADO con solo recibir un JSON que dijera APPROVED y un
-- payment_link_id, sin comprobar que lo hubiera mandado Wompi. Ahora lo verifica con el "secreto de eventos".
--
-- PASOS (ver estrategia en la carpeta SEGURIDAD SERVICIOS):
--   1. Correr este script. Crea los tres parametros SIN secreto y en modo LOG: el comportamiento no cambia.
--   2. En el tablero de Wompi (Desarrolladores > Secretos para integracion tecnica) copiar el secreto de
--      EVENTOS de produccion (NO es la llave privada) y guardarlo:
--         UPDATE general.parametros SET valortexto = '<secreto>' WHERE valorparametro = 'WOMPISECRETOEVENTOS';
--   3. Esperar unos dias y mirar en catalina.out las lineas  WOMPIFIRMA|...  Deben salir FIRMA_OK en los
--      pagos reales. Si salen FIRMA_INVALIDA, el secreto esta mal copiado o el evento no es de Wompi.
--   4. Cuando todos sean FIRMA_OK:
--         UPDATE general.parametros SET valortexto = 'ENFORCE' WHERE valorparametro = 'WOMPIFIRMAEVENTOMODO';
--      Volver atras es poner otra vez 'LOG'.
-- Idempotente: no pisa un valor que ya exista.

INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'WOMPIFIRMAEVENTOMODO', 'LOG' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'WOMPIFIRMAEVENTOMODO');

INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'WOMPISECRETOEVENTOS', '' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'WOMPISECRETOEVENTOS');

INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'WOMPISECRETOEVENTOSTEST', '' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'WOMPISECRETOEVENTOSTEST');

-- VERIFICACION (el secreto no se muestra: solo si esta o no puesto)
SELECT valorparametro, IF(valorparametro = 'WOMPIFIRMAEVENTOMODO', valortexto,
       IF(IFNULL(valortexto,'') = '', '(vacio)', '(puesto)')) AS estado
  FROM general.parametros
 WHERE valorparametro IN ('WOMPIFIRMAEVENTOMODO','WOMPISECRETOEVENTOS','WOMPISECRETOEVENTOSTEST');
