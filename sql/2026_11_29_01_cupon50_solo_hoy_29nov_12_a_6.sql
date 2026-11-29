-- CUPON 50% 25 ANOS - SOLO HOY DOMINGO 29 DE NOVIEMBRE, DE 12 M A 6 PM
-- Destino: segmentos EN RIESGO y POR RECUPERAR (envio de 500).
--
-- Sigue siendo la oferta 61, la unica del cupon del 50% (decision del 14-nov). Comprobado antes de
-- reusarla: 5.108 codigos historicos y CERO vivos, asi que no revive ninguno.
--
-- dias_caducidad se queda en 1 (con 0 desaparece de Envio de Publicidad), o sea que cada codigo
-- nace venciendo MANANA. Por eso la plantilla 84 de Brevo NO muestra {{ params.vence }}: dice
-- "solo hoy domingo 29" escrito fijo.
--
-- OBLIGATORIO DESPUES DEL ENVIO, para que de verdad valgan solo hoy:
--   UPDATE pizzaamericana.oferta_cliente SET fecha_caducidad = '2026-11-29'
--    WHERE idoferta = 61 AND ingreso_oferta >= '2026-11-29' AND fecha_caducidad > '2026-11-29';
--
-- Idempotente.

UPDATE pizzaamericana.oferta
   SET nombre_oferta  = 'CUPON 50% 25 ANOS - SOLO HOY 29 NOV (12 A 6)',
       habilitado     = 'S',
       fecha_desde    = '2026-11-29',
       fecha_hasta    = '2026-11-29',
       dias_caducidad = 1,
       tipo_caducidad = 'P',
       controla_hora  = 'S',
       hora_inicio    = 12,
       hora_fin       = 18,
       mensaje1       = 'SOLO HOY domingo 29, de 12 del dia a 6 de la tarde, tu pizza con 50% de descuento en Pizza Americana. Usa tu codigo al pedir: llama al 604 4444553 o acercate a un punto de venta. Compra minima $40.000, tope de descuento $30.000.'
 WHERE idoferta = 61;

UPDATE pizzaamericana.plantilla_brevo
   SET nombre = 'Cupon 50% 25 anos (SOLO HOY 29 nov, 12 a 6)'
 WHERE idplantilla = 84;
