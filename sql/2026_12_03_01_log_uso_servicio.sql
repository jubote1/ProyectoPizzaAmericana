-- Bitacora de quien llama a un servicio del central.
-- Base pizzaamericana (central).
--
-- POR QUE
--
-- `GetClienteIA` no lo llama ninguna pantalla del repositorio: se usa desde afuera, y nadie
-- sabe quien. Mientras no se sepa NO se le puede poner autenticacion sin romperle el trabajo a
-- alguien. Esta tabla responde esa pregunta sola, en unos dias, sin pedirle el log del servidor
-- a nadie.
--
-- QUE SE GUARDA Y QUE NO
--
-- Quien llama (IP, programa, pagina de origen) y COMO viene el parametro, nunca su valor:
-- `detalle` dice "telefono=10 digitos" o "telefono=vacio", jamas el telefono. Un registro de
-- diagnostico no tiene por que llevar datos de clientes.
--
-- Sirve para cualquier otro servicio del que haga falta saber lo mismo: el campo `servicio`
-- identifica cual.
--
-- Idempotente.

CREATE TABLE IF NOT EXISTS pizzaamericana.log_uso_servicio (
  idlog       BIGINT       NOT NULL AUTO_INCREMENT,
  servicio    VARCHAR(60)  NOT NULL,
  ip          VARCHAR(45)  NOT NULL DEFAULT '',
  user_agent  VARCHAR(255) NOT NULL DEFAULT '',
  referer     VARCHAR(255) NOT NULL DEFAULT '',
  metodo      VARCHAR(10)  NOT NULL DEFAULT '',
  detalle     VARCHAR(120) NOT NULL DEFAULT '',
  fecha       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (idlog),
  KEY idx_log_uso_servicio_fecha (servicio, fecha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;

-- Para leerla despues:
--
--   SELECT servicio, ip, user_agent, COUNT(*) veces,
--          MIN(fecha) desde, MAX(fecha) hasta
--     FROM pizzaamericana.log_uso_servicio
--    WHERE servicio = 'GetClienteIA'
--    GROUP BY servicio, ip, user_agent
--    ORDER BY veces DESC;

SELECT COUNT(*) AS filas_hoy FROM pizzaamericana.log_uso_servicio;
