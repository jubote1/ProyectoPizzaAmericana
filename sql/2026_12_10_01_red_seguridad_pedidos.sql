-- =====================================================================
-- RED DE SEGURIDAD DE PEDIDOS QUE NO LLEGARON A LA TIENDA
-- 2026-12-10
--
-- POR QUE
--
-- Habia red de seguridad para el contact center (origen 'C'), para RAPPI y
-- para la tienda virtual vieja ('T'). Para DIDI, para el bot (CRM) y para
-- GloriaFood (TK) no habia ninguna: si el pedido se queda sin salir, nadie
-- reintenta y nadie avisa.
--
-- Medido del 9-nov al 9-dic de 2026 en pizzaamericana.pedido:
--   * 37 pedidos finalizados que nunca se mandaron, $1.904.900.
--     29 de ellos ($1.494.500) en Envigado entre el 9 y el 22 de noviembre,
--     trece dias seguidos: 16 de DIDI, 7 de RAPPI y 6 del bot.
--   * 11 pedidos PAGADOS por $1.609.590 que la cocina nunca vio.
--
-- QUE INSTALA
--
-- Solo parametros y la lista de correo. No crea ni altera tablas: el proceso
-- nuevo (Servicios/RedSeguridadPedidos) lee de `pedido` y marca los avisos en
-- `pedidos_pendiente`, que ya existe.
--
-- Se puede correr varias veces sin dañar nada.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Canales que vigila la red, con los minutos que espera antes de
--    reintentar cada uno.
--
--    El numero tiene que ser MAS de lo que tarda el envio normal del canal o
--    la red se pelea con un envio que va en camino. Medido en 30 dias:
--      DIDI y RAPPI llegan en 6 segundos  -> 5 minutos sobra
--      el bot (CRM) llega en 3,8 minutos  -> 5 minutos
--      TK y APP llegan en 7,3 y 8,2 min, y hoy los empuja una persona a mano
--                                         -> 15 minutos, para que la red sea
--                                            red y no reemplace a la persona
--
--    RAPPI y 'C' NO van aqui a proposito: ya tienen su propio proceso y de
--    origen 'C' no se perdio ni un pedido en el mes medido.
-- ---------------------------------------------------------------------
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('REDSEGCANALES', NULL, 'CRM:5,DID:5,TK:15,APP:15', NULL)
ON DUPLICATE KEY UPDATE valortexto = VALUES(valortexto);

-- ---------------------------------------------------------------------
-- 2. Pasado este tiempo un pedido YA NO SE REENVIA SOLO, solo se avisa.
--
--    Es el seguro mas importante de todo esto. Si una tienda estuvo caida
--    media tarde y vuelve, soltarle de golpe a la cocina todo lo represado es
--    peor que el problema original: el cliente ya se fue hace rato. Pasado el
--    limite lo decide una persona.
-- ---------------------------------------------------------------------
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('REDSEGMAXMINUTOS', 60, NULL, NULL)
ON DUPLICATE KEY UPDATE valornumerico = VALUES(valornumerico);

-- ---------------------------------------------------------------------
-- 3. Minutos DESDE EL PAGO para avisar que un pedido pagado no esta en la
--    tienda. El reloj empieza cuando entro la plata, no cuando se creo el
--    pedido: lo que importa aqui es cuanto lleva el cliente pagado y sin nada.
--
--    QUE SE REENVIA Y QUE NO (vale para los dos grupos):
--    solo se reenvia solo lo que NADIE intento nunca, que se reconoce porque
--    `pedido.envio_tienda_en_curso` esta vacio -esa marca se pone al empezar un
--    envio y solo se borra cuando la tienda confirma-. Si ya se intento, no se
--    puede descartar que la tienda lo tenga y el que fallara fuera el aviso de
--    vuelta, asi que se avisa y lo mira una persona. Por el otro lado no hay
--    camino: la tabla `pedido` de las tiendas tiene `idpedidocontact` pero
--    NADIE la llena (cero en los 973 pedidos de diciembre de Calasanz), asi que
--    a la tienda no se le puede preguntar si ya tiene un pedido del central.
-- ---------------------------------------------------------------------
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('REDSEGPAGADOMIN', 10, NULL, NULL)
ON DUPLICATE KEY UPDATE valornumerico = VALUES(valornumerico);

-- ---------------------------------------------------------------------
-- 4. Cuantas veces se avisa el MISMO pedido antes de callar.
--
--    Tres y no una (CANTVECESPENDIENTE vale 1) porque un pedido pagado sin
--    llegar es plata cobrada: si el primer correo llega mientras nadie mira,
--    hay dos oportunidades mas.
-- ---------------------------------------------------------------------
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('REDSEGVECESAVISO', 3, NULL, NULL)
ON DUPLICATE KEY UPDATE valornumerico = VALUES(valornumerico);

-- ---------------------------------------------------------------------
-- 5. Interruptor del reintento automatico.
--
--    En 'N' la red sigue avisando pero no manda nada sola. Es la forma de
--    apagar el automatico sin quedarse ciego, que es lo que habria hecho
--    falta en Envigado.
-- ---------------------------------------------------------------------
INSERT INTO general.parametros (valorparametro, valornumerico, valortexto, valornumericod)
VALUES ('REDSEGREENVIAR', NULL, 'S', NULL)
ON DUPLICATE KEY UPDATE valortexto = VALUES(valortexto);

-- ---------------------------------------------------------------------
-- 6. A quien le llega el correo.
--
--    Se siembra con la misma gente de REPPEDIDOPENDIENTE, que es exactamente
--    el publico de esto, pero en su propio parametro para poderlo afinar
--    aparte sin tocar las tres redes viejas.
-- ---------------------------------------------------------------------
INSERT IGNORE INTO general.parametros_correo (valorparametro, correo)
SELECT 'REDSEGURIDADPEDIDO', correo
  FROM general.parametros_correo
 WHERE valorparametro = 'REPPEDIDOPENDIENTE';

INSERT IGNORE INTO general.parametros_correo (valorparametro, correo)
VALUES ('REDSEGURIDADPEDIDO', 'tecnologia@pizzaamericana.com.co');

-- ---------------------------------------------------------------------
-- Verificacion
-- ---------------------------------------------------------------------
SELECT valorparametro, valornumerico, valortexto
  FROM general.parametros
 WHERE valorparametro LIKE 'REDSEG%'
 ORDER BY valorparametro;

SELECT correo FROM general.parametros_correo
 WHERE valorparametro = 'REDSEGURIDADPEDIDO' ORDER BY correo;
