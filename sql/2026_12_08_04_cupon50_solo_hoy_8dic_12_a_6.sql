-- CUPON 50% 25 ANOS - SOLO HOY MARTES 8 DE DICIEMBRE, DE 12 M A 6 PM, SOLO PUNTO DE VENTA
--
-- Sigue siendo la oferta 61 (la unica del cupon del 50%). Se reusa la configuracion del 6-dic
-- (canales='M', solo mostrador) y se cambia la fecha y la franja: de 12-17 a 12-18
-- (la regla es hora >= inicio y hora < fin, o sea de 12:00 a 5:59 p.m.).
-- Comprobado antes de reusarla: 6.397 codigos historicos y CERO vivos.
--
-- dias_caducidad se queda en 1 (con 0 desaparece de Envio de Publicidad): cada codigo nace venciendo
-- MANANA. OBLIGATORIO DESPUES DEL ENVIO, para que valgan solo hoy:
--   UPDATE pizzaamericana.oferta_cliente SET fecha_caducidad = '2026-12-08'
--    WHERE idoferta = 61 AND ingreso_oferta >= '2026-12-08' AND fecha_caducidad > '2026-12-08';
--
-- La plantilla 84 de Brevo se reescribio por la API (martes 8, 12 m. a 6 p.m.).
-- Idempotente.

UPDATE pizzaamericana.oferta
   SET nombre_oferta  = 'CUPON 50% 25 ANOS - SOLO HOY 8 DIC (12 A 6, SOLO PUNTO DE VENTA)',
       habilitado     = 'S',
       fecha_desde    = '2026-12-08',
       fecha_hasta    = '2026-12-08',
       dias_caducidad = 1,
       tipo_caducidad = 'P',
       controla_hora  = 'S',
       hora_inicio    = 12,
       hora_fin       = 18,
       canales        = 'M',
       mensaje1       = 'SOLO HOY martes 8 de diciembre, de 12 del dia a 6 de la tarde, tu pizza con 50% de descuento en Pizza Americana. Presenta tu codigo en la caja de un punto de venta (no aplica a domicilio, telefono ni aplicaciones). Compra minima $40.000, tope de descuento $30.000.'
 WHERE idoferta = 61;

UPDATE pizzaamericana.plantilla_brevo
   SET nombre = 'Cupon 50% 25 anos (SOLO HOY 8 dic, 12 a 6, PUNTO DE VENTA)'
 WHERE idplantilla = 84;
