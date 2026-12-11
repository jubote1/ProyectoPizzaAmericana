-- Ajustes al banco de preguntas de "15 Minutos o Gratis", pedidos por Juan David
-- el 11-dic-2026 despues de medir el acierto de las primeras 332 respuestas.
--
-- 1) Se retira la pregunta 7 ("una especialidad que se cobra aparte"): 18% de
--    acierto, el peor del banco. No es desconocimiento: 6 de 11 contestaron
--    "si, siempre aplica". La palabra "especialidad" significa para el auxiliar
--    el SABOR de la pizza, asi que la pregunta se lee como algo sin sentido.
--    No se borra, se inactiva (regla del banco: las preguntas nunca se borran).
--
-- 2) La pregunta 11 ("que datos son OBLIGATORIOS") pasa a tener como respuesta
--    correcta "Nombres, apellidos y telefono". Antes era solo "Nombres y
--    apellidos", y 8 de 18 contestaron "Solo el telefono": la pregunta estaba
--    castigando a quien hace lo correcto, porque en caja se toma el nombre Y el
--    telefono. Se cambia el VINCULO de la pregunta a una opcion nueva; el
--    catalogo opcion_respuesta no se edita nunca (se reutiliza por texto).
--
-- El historico de respuesta_empleado NO se toca: esa tabla guarda su propio
-- campo 'correcta' al momento de responder.
--
-- Se puede correr varias veces sin danar nada.

-- ---------------------------------------------------------------- 1. pregunta 7
UPDATE general.pregunta_empleado
   SET activo = 0
 WHERE id = 7;

-- --------------------------------------------------------------- 2. pregunta 11
INSERT INTO general.opcion_respuesta (contenido)
SELECT 'Nombres, apellidos y telefono'
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM general.opcion_respuesta
                                   WHERE contenido = 'Nombres, apellidos y telefono') x);

UPDATE general.opcion_respuesta_pregunta orp
  JOIN general.opcion_respuesta nueva
    ON nueva.contenido = 'Nombres, apellidos y telefono'
  JOIN general.opcion_respuesta vieja
    ON vieja.id = orp.idopcion AND vieja.contenido = 'Nombres y apellidos'
   SET orp.idopcion = nueva.id,
       orp.correcta = 1
 WHERE orp.idpregunta = 11;
