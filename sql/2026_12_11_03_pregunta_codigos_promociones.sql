-- Pregunta 16 del lote por rol: codigos promocionales que no se combinan con
-- promociones. Se habia dejado por fuera el 11-dic porque faltaban el war y el
-- POS; Juan David confirma ese mismo dia que ya quedaron instalados, asi que el
-- cajero ya ve el comportamiento en pantalla y la pregunta tiene sentido.
--
-- La regla (capaDAOCC/AcumulacionPromoDAO): por defecto NINGUN codigo se combina
-- con una promocion; se habilita oferta por oferta con oferta.acumula_promocion,
-- y hoy las 54 ofertas estan en N. Por eso la respuesta correcta se redacta como
-- lo que el cajero ve: el rechazo es lo normal, no es un error que reportar.
--
-- Va a servicio al cliente (4) y servicio en linea (7), que son los dos que
-- digitan codigos. Se puede correr varias veces sin danar nada.

INSERT INTO general.pregunta_empleado (descripcion, fecha_inicio, fecha_final, activo)
SELECT 'El pedido ya tiene una promocion y el sistema no deja aplicar un codigo. Que pasa?', '2026-12-11', '2027-06-30', 1
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado WHERE descripcion = 'El pedido ya tiene una promocion y el sistema no deja aplicar un codigo. Que pasa?') z);
SET @p := (SELECT id FROM general.pregunta_empleado WHERE descripcion = 'El pedido ya tiene una promocion y el sistema no deja aplicar un codigo. Que pasa?' LIMIT 1);

INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 4 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 4) z);
INSERT INTO general.pregunta_empleado_tipo (idpregunta, idtipoempleado)
SELECT @p, 7 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.pregunta_empleado_tipo WHERE idpregunta = @p AND idtipoempleado = 7) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Es lo normal: un codigo no se combina con una promocion' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Es lo normal: un codigo no se combina con una promocion') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Es lo normal: un codigo no se combina con una promocion' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 1 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Es un error del sistema, hay que reportarlo' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Es un error del sistema, hay que reportarlo') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Es un error del sistema, hay que reportarlo' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Hay que anular y volver a tomar el pedido' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Hay que anular y volver a tomar el pedido') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Hay que anular y volver a tomar el pedido' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);

INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Se le aplica el descuento a mano' WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta WHERE contenido = 'Se le aplica el descuento a mano') z);
SET @o := (SELECT id FROM general.opcion_respuesta WHERE contenido = 'Se le aplica el descuento a mano' LIMIT 1);
INSERT INTO general.opcion_respuesta_pregunta (idopcion, idpregunta, correcta)
SELECT @o, @p, 0 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta_pregunta WHERE idopcion = @o AND idpregunta = @p) z);
