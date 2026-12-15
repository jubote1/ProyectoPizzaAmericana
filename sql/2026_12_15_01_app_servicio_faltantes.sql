-- =====================================================================================
-- Registra en app_servicio los servicios de las apps que el filtro de token aun no medía.
-- 15-dic-2026. Idempotente (INSERT IGNORE). Todo en modo LOG: NO bloquea nada; solo hace
-- que AppTokenFilter anote (APPTOKEN|...) las llamadas sin token de estos servicios.
-- Fuente: inventario_servicios_seguridad (equipo de la app) cruzado con app_servicio.
-- confirmado='N' hasta que quien mantiene la app confirme que el servicio es suyo.
-- Reversa: DELETE FROM pizzaamericana.app_servicio WHERE nota LIKE '%[15-dic]%';
-- =====================================================================================
INSERT IGNORE INTO pizzaamericana.app_servicio (patron_url, aplicacion, modo, confirmado, nota) VALUES
('/CambiarFormaPagoPedidoApp','DOMICILIARIOS','LOG','N','[15-dic] Recibe claveusuario por URL y el central la retransmite a la tienda.'),
('/GetTiendas','OPERACIONES','LOG','N','[15-dic] Tambien lo usan pantallas y esta en SESION+ENFORCE en servicio_acceso: ojo al prender el interruptor general.'),
('/ObtenerTiposActaAPP','OPERACIONES','LOG','N','[15-dic] Ya valida Firebase por si mismo.'),
('/CRUDTiempoPedido','OPERACIONES','LOG','N','[15-dic] MIXTO en servicio_acceso.'),
('/ConsultarBloqueosTienda','OPERACIONES','LOG','N','[15-dic]'),
('/CRUDTiendaBloqueada','OPERACIONES','LOG','N','[15-dic] MIXTO en servicio_acceso.'),
('/AprobarBloqueoTienda','OPERACIONES','LOG','N','[15-dic] Aprueba un bloqueo de tienda.'),
('/GenerarReporteOperacion','OPERACIONES','LOG','N','[15-dic]'),
('/ObtenerEstadisticasPlataformas','OPERACIONES','LOG','N','[15-dic]'),
('/ObtenerEstadisticasPromocionAPP','OPERACIONES','LOG','N','[15-dic]'),
('/ObtenerEmpleadosTiendaAPP','OPERACIONES','LOG','N','[15-dic] Datos de empleados.'),
('/ObtenerEncuestaTiendasAPP','OPERACIONES','LOG','N','[15-dic]'),
('/ObtenerEncuestaDetalleTiendasAPP','OPERACIONES','LOG','N','[15-dic]'),
('/InsertarEncabezadoEncuestaTiendasAPP','OPERACIONES','LOG','N','[15-dic] Escribe.'),
('/InsertarDetalleEncuestaTiendasAPP','OPERACIONES','LOG','N','[15-dic] Escribe.'),
('/ObtenerResultadoEncuestaOperacion','OPERACIONES','LOG','N','[15-dic]'),
('/ObtenerResultadoEncuestaOperacionDet','OPERACIONES','LOG','N','[15-dic]');
