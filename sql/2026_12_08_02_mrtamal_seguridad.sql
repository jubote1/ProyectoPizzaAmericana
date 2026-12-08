-- 8-dic-2026. Seguridad de Mr. Tamal (servicio prestado a esa marca; SI se usa: 6 pagos sep-dic 2026).
--
-- 1) /TratarPedidoMrTamalKuno no validaba ninguna llave: cualquiera podia generar links de cobro en las
--    cuentas Wompi de Mr. Tamal y mandar SMS y correos. Ahora compara el encabezado Authorization con
--    tienda_franquicia_wompi.auth de la tienda (restaurant_token). Cada una de las 8 tiendas ha mandado
--    SIEMPRE la misma llave desde 2024; este script la copia del log de llamadas.
-- 2) /ObtenerRespuestaWompiMrTamal avisaba "pago recibido" a la tienda con solo recibir un JSON. Ahora le
--    pregunta a Wompi (GET transactions/{id} con la llave de esa cuenta) si el pago existe y es de ese link.
--
-- Las dos cosas escriben MRTAMALSEG|... en catalina.out. Parametro MRTAMALSEGURIDADMODO:
--   LOG (por defecto) = solo registra.  ENFORCE = rechaza la llave invalida / no avisa un pago no confirmado.
--   Revisar:  grep 'MRTAMALSEG|' /opt/tomcat/logs/catalina.out
--   Si todo sale LLAVE_OK y CONFIRMADO:
--     UPDATE general.parametros SET valortexto = 'ENFORCE' WHERE valorparametro = 'MRTAMALSEGURIDADMODO';
-- Idempotente. La tabla tiene 8 filas: el ALTER es instantaneo.

SET @existe := (SELECT COUNT(*) FROM information_schema.columns
                 WHERE table_schema = 'pizzaamericana' AND table_name = 'tienda_franquicia_wompi' AND column_name = 'auth');
SET @sql := IF(@existe = 0,
  'ALTER TABLE pizzaamericana.tienda_franquicia_wompi ADD COLUMN auth VARCHAR(100) NOT NULL DEFAULT ''''',
  'SELECT ''columna auth ya existe''');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- La llave de cada tienda, tomada del log (solo tiendas que siempre mandaron una unica llave).
UPDATE pizzaamericana.tienda_franquicia_wompi t
  JOIN (SELECT CAST(REGEXP_SUBSTR(REGEXP_SUBSTR(k.datos_json, '"restaurant_token":"?[0-9]+'), '[0-9]+$') AS UNSIGNED) AS tok,
               MAX(k.header) AS llave
          FROM pizzaamericana.log_pedido_virtual_kuno k
         WHERE k.header NOT IN (SELECT auth FROM pizzaamericana.auth_kuno)
           AND k.datos_json LIKE '%restaurant_token%'
         GROUP BY tok
        HAVING COUNT(DISTINCT k.header) = 1) x ON x.tok = t.idtienda
   SET t.auth = x.llave
 WHERE t.auth = '';

INSERT INTO general.parametros (valorparametro, valortexto)
SELECT 'MRTAMALSEGURIDADMODO', 'LOG' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM general.parametros WHERE valorparametro = 'MRTAMALSEGURIDADMODO');

-- VERIFICACION (la llave no se muestra, solo el largo)
SELECT idtienda, LENGTH(auth) AS largo_llave FROM pizzaamericana.tienda_franquicia_wompi ORDER BY idtienda;
SELECT valorparametro, valortexto FROM general.parametros WHERE valorparametro = 'MRTAMALSEGURIDADMODO';
