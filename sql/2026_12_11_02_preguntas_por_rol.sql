-- Preguntas a empleados por rol, aprobadas por Juan David el 11-dic-2026.
--
-- POR QUE: hasta hoy las 18 preguntas del banco eran TODAS de "15 Minutos o
-- Gratis", una campana que es SOLO DE MOSTRADOR. 32 domiciliarios habian
-- contestado 123 preguntas (el 37% del banco) sobre algo que no ejecutan nunca,
-- mientras el enrutamiento obligatorio lleva prendido en las 11 tiendas desde el
-- 2 de diciembre y nadie les habia preguntado nada de su propio trabajo.
--
-- Son 15 preguntas nuevas, todas sobre cosas que YA estan en produccion y que la
-- persona ve con sus ojos:
--   6 para el domiciliario (cargo 3): enrutamiento, cola, marcar la entrega.
--   4 para servicio al cliente (cargos 4 y 7): datos del cliente, anular item,
--     preguntas obligatorias del producto.
--   5 para administracion del punto de venta (cargos 1 y 2): cierre con QR de
--     Bold, novedades de biometria, salidas sin registrar.
--
-- NO se incluyo la de "codigos que no se combinan con promociones": esa regla
-- todavia no esta desplegada (faltan el war y el POS), y no se puede preguntar
-- por algo que el cajero aun no ve en la pantalla.
--
-- Vigencia 2026-12-11 a 2027-06-30: es conocimiento de operacion, no de campana.
-- Se puede correr varias veces sin danar nada.

-- ------------------------------------------------------------ pregunta 1
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'El sistema le arma el viaje sugerido. Puede salir con un pedido que no este en esa ruta?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'El sistema le arma el viaje sugerido. Puede salir con un pedido que no este en esa ruta?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'El sistema le arma el viaje sugerido. Puede salir con un pedido que no este en esa ruta?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 3 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 3) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No, el viaje debe salir completo y tal como lo sugiere el sistema' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No, el viaje debe salir completo y tal como lo sugiere el sistema') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No, el viaje debe salir completo y tal como lo sugiere el sistema' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, puede llevar el que quiera' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, puede llevar el que quiera') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, puede llevar el que quiera' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, mientras le avise al administrador despues' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, mientras le avise al administrador despues') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, mientras le avise al administrador despues' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo si el pedido es de la misma zona' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo si el pedido es de la misma zona') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo si el pedido es de la misma zona' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 2
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Necesita salir sin enrutar por una urgencia. Quien lo autoriza?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Necesita salir sin enrutar por una urgencia. Quien lo autoriza?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Necesita salir sin enrutar por una urgencia. Quien lo autoriza?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 3 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 3) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Un administrador con su clave, y queda registrado' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Un administrador con su clave, y queda registrado') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Un administrador con su clave, y queda registrado' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Nadie, simplemente sale' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Nadie, simplemente sale') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Nadie, simplemente sale' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Otro domiciliario' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Otro domiciliario') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Otro domiciliario' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El cliente por telefono' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El cliente por telefono') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El cliente por telefono' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 3
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'En que momento debe marcar la entrega en la aplicacion?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'En que momento debe marcar la entrega en la aplicacion?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'En que momento debe marcar la entrega en la aplicacion?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 3 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 3) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Al entregarle el pedido al cliente' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Al entregarle el pedido al cliente') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Al entregarle el pedido al cliente' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Al regresar a la tienda' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Al regresar a la tienda') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Al regresar a la tienda' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Al final del turno' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Al final del turno') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Al final del turno' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Cuando el administrador se lo pida' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Cuando el administrador se lo pida') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Cuando el administrador se lo pida' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 4
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Si marca todas las entregas al volver a la tienda, que pasa?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Si marca todas las entregas al volver a la tienda, que pasa?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Si marca todas las entregas al volver a la tienda, que pasa?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 3 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 3) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Sus pedidos quedan contados como demorados sin haberlo sido' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Sus pedidos quedan contados como demorados sin haberlo sido') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Sus pedidos quedan contados como demorados sin haberlo sido' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No pasa nada, es igual' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No pasa nada, es igual') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No pasa nada, es igual' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El sistema los borra' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El sistema los borra') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El sistema los borra' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Le asignan un pedido extra' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Le asignan un pedido extra') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Le asignan un pedido extra' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 5
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Que decide a quien le toca el proximo pedido?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Que decide a quien le toca el proximo pedido?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Que decide a quien le toca el proximo pedido?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 3 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 3) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El orden de llegada a la cola de domiciliarios' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El orden de llegada a la cola de domiciliarios') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El orden de llegada a la cola de domiciliarios' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Lo decide el administrador cada vez' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Lo decide el administrador cada vez') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Lo decide el administrador cada vez' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El que primero lo pida' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El que primero lo pida') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El que primero lo pida' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El valor del pedido' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El valor del pedido') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El valor del pedido' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 6
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Marca una entrega lejos de la direccion del cliente. Que ocurre?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Marca una entrega lejos de la direccion del cliente. Que ocurre?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Marca una entrega lejos de la direccion del cliente. Que ocurre?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 3 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 3) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Queda una novedad registrada con su ubicacion' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Queda una novedad registrada con su ubicacion') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Queda una novedad registrada con su ubicacion' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No queda ningun rastro' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No queda ningun rastro') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No queda ningun rastro' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El pedido se anula' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El pedido se anula') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El pedido se anula' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Se le descuenta el domicilio' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Se le descuenta el domicilio') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Se le descuenta el domicilio' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 7
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'En que momento se le piden los datos al cliente en caja?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'En que momento se le piden los datos al cliente en caja?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'En que momento se le piden los datos al cliente en caja?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 4 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 4) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 7 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 7) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Al tomar el pedido, antes de cerrarlo' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Al tomar el pedido, antes de cerrarlo') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Al tomar el pedido, antes de cerrarlo' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Al final, si el cliente los ofrece' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Al final, si el cliente los ofrece') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Al final, si el cliente los ofrece' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo si el pedido es para llevar' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo si el pedido es para llevar') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo si el pedido es para llevar' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo cuando el cliente reclama algo' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo cuando el cliente reclama algo') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo cuando el cliente reclama algo' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 8
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Para que sirve tomarle los datos al cliente en el punto de venta?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Para que sirve tomarle los datos al cliente en el punto de venta?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Para que sirve tomarle los datos al cliente en el punto de venta?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 4 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 4) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 7 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 7) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Para reconocerlo, acumularle puntos y poder ofrecerle despues' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Para reconocerlo, acumularle puntos y poder ofrecerle despues') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Para reconocerlo, acumularle puntos y poder ofrecerle despues' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo para imprimir la factura' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo para imprimir la factura') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo para imprimir la factura' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Para nada, es un requisito del sistema' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Para nada, es un requisito del sistema') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Para nada, es un requisito del sistema' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo si paga con tarjeta' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo si paga con tarjeta') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo si paga con tarjeta' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 9
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'El cliente se arrepiente de un solo producto ya digitado. Que hace?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'El cliente se arrepiente de un solo producto ya digitado. Que hace?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'El cliente se arrepiente de un solo producto ya digitado. Que hace?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 4 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 4) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 7 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 7) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Anular ese item, no el pedido completo' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Anular ese item, no el pedido completo') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Anular ese item, no el pedido completo' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Anular el pedido y volverlo a tomar' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Anular el pedido y volverlo a tomar') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Anular el pedido y volverlo a tomar' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Dejarlo y cobrarlo igual' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Dejarlo y cobrarlo igual') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Dejarlo y cobrarlo igual' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Llamar siempre al administrador' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Llamar siempre al administrador') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Llamar siempre al administrador' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 10
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Una pregunta obligatoria del producto (tamano, masa, sabor). Se puede saltar?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Una pregunta obligatoria del producto (tamano, masa, sabor). Se puede saltar?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Una pregunta obligatoria del producto (tamano, masa, sabor). Se puede saltar?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 4 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 4) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 7 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 7) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No, hay que responderla para poder continuar' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No, hay que responderla para poder continuar') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No, hay que responderla para poder continuar' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, se puede dejar en blanco' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, se puede dejar en blanco') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, se puede dejar en blanco' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo el administrador puede saltarla' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo el administrador puede saltarla') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo el administrador puede saltarla' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Se salta si el cliente tiene afan' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Se salta si el cliente tiene afan') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Se salta si el cliente tiene afan' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 11
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Hubo ventas por QR de Bold en la jornada. Puede cerrar el dia sin conciliarlas?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Hubo ventas por QR de Bold en la jornada. Puede cerrar el dia sin conciliarlas?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Hubo ventas por QR de Bold en la jornada. Puede cerrar el dia sin conciliarlas?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 1) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 2 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 2) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No, conciliar el QR es obligatorio para cerrar' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No, conciliar el QR es obligatorio para cerrar') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No, conciliar el QR es obligatorio para cerrar' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, se concilia al dia siguiente' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, se concilia al dia siguiente') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, se concilia al dia siguiente' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo si el total coincide' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo si el total coincide') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo si el total coincide' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, es un paso opcional' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, es un paso opcional') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, es un paso opcional' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 12
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Para cerrar el dia, de que dia hay que haber explicado las novedades de biometria?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Para cerrar el dia, de que dia hay que haber explicado las novedades de biometria?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Para cerrar el dia, de que dia hay que haber explicado las novedades de biometria?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 1) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 2 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 2) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Las del dia anterior' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Las del dia anterior') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Las del dia anterior' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Las del mismo dia' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Las del mismo dia') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Las del mismo dia' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Las de toda la semana' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Las de toda la semana') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Las de toda la semana' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No hay que explicar ninguna' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No hay que explicar ninguna') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No hay que explicar ninguna' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 13
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Un domiciliario temporal se fue sin registrar la salida. Puede cerrar el dia?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Un domiciliario temporal se fue sin registrar la salida. Puede cerrar el dia?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Un domiciliario temporal se fue sin registrar la salida. Puede cerrar el dia?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 1) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 2 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 2) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No, hay que darle la salida antes de cerrar' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No, hay que darle la salida antes de cerrar') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No, hay que darle la salida antes de cerrar' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, el sistema se la pone solo' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, el sistema se la pone solo') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, el sistema se la pone solo' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, no afecta el cierre' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, no afecta el cierre') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, no afecta el cierre' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo avisandole al lider de zona' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo avisandole al lider de zona') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo avisandole al lider de zona' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 14
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Un empleado interno quedo sin registrar la salida. Que pasa al cerrar?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Un empleado interno quedo sin registrar la salida. Que pasa al cerrar?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Un empleado interno quedo sin registrar la salida. Que pasa al cerrar?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 1) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 2 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 2) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Sale una alerta, pero el cierre puede continuar' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Sale una alerta, pero el cierre puede continuar') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Sale una alerta, pero el cierre puede continuar' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'El cierre queda bloqueado' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'El cierre queda bloqueado') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'El cierre queda bloqueado' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No pasa nada ni avisa' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No pasa nada ni avisa') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No pasa nada ni avisa' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Se borra su jornada' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Se borra su jornada') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Se borra su jornada' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

-- ------------------------------------------------------------ pregunta 15
INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'Para darle la salida a alguien que ya se fue, puede usar la cedula de otra persona?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'Para darle la salida a alguien que ya se fue, puede usar la cedula de otra persona?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'Para darle la salida a alguien que ya se fue, puede usar la cedula de otra persona?' LIMIT 1);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 1) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 2 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 2) z);
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'No, nunca' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'No, nunca') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'No, nunca' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, si es de la misma tienda' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, si es de la misma tienda') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, si es de la misma tienda' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Si, mientras quede la observacion' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Si, mientras quede la observacion') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Si, mientras quede la observacion' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Solo si el empleado lo autoriza' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Solo si el empleado lo autoriza') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Solo si el empleado lo autoriza' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

