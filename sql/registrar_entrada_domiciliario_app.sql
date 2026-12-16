-- Registro del servicio de entrada a tienda desde la App de Domiciliarios.
-- Permite validar radio y registrar llegada desde la app con el mismo esquema de token.

INSERT INTO pizzaamericana.app_servicio (patron_url, aplicacion, modo, confirmado, nota)
VALUES ('/RegistrarEntradaDomiciliarioApp', 'DOMICILIARIOS', 'LOG', 'S',
        'Consulta elegibilidad y registra la entrada a tienda del domiciliario desde la app.')
ON DUPLICATE KEY UPDATE aplicacion = VALUES(aplicacion), confirmado = VALUES(confirmado), nota = VALUES(nota);

INSERT INTO pizzaamericana.servicio_acceso (patron_url, clase, modo, riesgo, nota)
VALUES ('/RegistrarEntradaDomiciliarioApp', 'EXTERNO', 'LOG', 'medio',
        'App de Domiciliarios. Protegido por AppTokenFilter.')
ON DUPLICATE KEY UPDATE clase = VALUES(clase), nota = VALUES(nota);

-- Radio maximo de tolerancia en el servidor (en metros) para aceptar la entrada desde la app.
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('RADIOENTRADADOMICILIARIO', 150, '', 0)
ON DUPLICATE KEY UPDATE valorparametro = valorparametro;
