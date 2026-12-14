package utilidadesCC;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;

import capaControladorCC.RegistroHorasCtrl;
import capaDAOCC.GeneralDAO;
import capaDAOCC.RegistroHorasDAO;
import capaModeloCC.Correo;
import capaModeloCC.CorreoElectronico;

/**
 * El informe de horas de medio tiempo: sale los lunes desde las 6:00 con la
 * semana anterior. Se revisa cada 10 minutos y queda marcado en la base, asi
 * que si el Tomcat estaba apagado el lunes sale cuando vuelva, y una sola vez.
 */
public class ProgramadorReporteHoras {

	private static final int HORA_DE_ENVIO = 6;
	private static final String LISTA = "REPORTEHORASMEDIOTIEMPO";
	private static ScheduledExecutorService reloj = null;

	public static synchronized void arrancar() {
		if (reloj != null && !reloj.isShutdown()) {
			return;
		}
		reloj = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
			public Thread newThread(final Runnable r) {
				final Thread hilo = new Thread(r, "reporte-horas");
				hilo.setDaemon(true);
				return (hilo);
			}
		});
		// Todo envuelto: una excepcion sin capturar cancelaria el reloj para siempre.
		reloj.scheduleWithFixedDelay(new Runnable() {
			public void run() {
				try {
					revisar(LocalDateTime.now(RegistroHorasCtrl.ZONA));
				} catch (final Throwable t) {
					Logger.getLogger("log_file").error("ProgramadorReporteHoras: " + t.toString());
				}
			}
		}, 2, 10, TimeUnit.MINUTES);
	}

	public static synchronized void detener() {
		if (reloj != null) {
			reloj.shutdownNow();
			reloj = null;
		}
	}

	/** La semana que toca informar en este momento, o null si todavia no es hora. */
	public static LocalDate semanaPorInformar(LocalDateTime ahora) {
		LocalDate inicio = RegistroHorasCtrl.semanaAnterior(ahora.toLocalDate());
		return ahora.isBefore(inicio.plusWeeks(1).atTime(HORA_DE_ENVIO, 0)) ? null : inicio;
	}

	private static void revisar(LocalDateTime ahora) throws Exception {
		LocalDate inicio = semanaPorInformar(ahora);
		// Sin registros hasta esa semana no hay nada que contar (recien instalado).
		if (inicio == null || !RegistroHorasDAO.hayRegistrosHasta(inicio.plusDays(6))
				|| !RegistroHorasDAO.apartarSemana(inicio)) {
			return;
		}
		boolean enviado = false;
		try {
			enviado = enviar(inicio);
		} finally {
			if (!enviado) {
				RegistroHorasDAO.soltarSemana(inicio);
			}
		}
	}

	private static boolean enviar(LocalDate inicio) throws Exception {
		ArrayList correos = GeneralDAO.obtenerCorreosParametro(LISTA);
		CorreoElectronico cuenta = ControladorEnvioCorreo.recuperarCorreo("CUENTACORREOREPORTES",
				"CLAVECORREOREPORTE");
		if (correos.isEmpty() || cuenta.getCuentaCorreo() == null || cuenta.getCuentaCorreo().trim().isEmpty()) {
			Logger.getLogger("log_file").error("ProgramadorReporteHoras: faltan destinatarios (" + LISTA
					+ ") o la cuenta de correo de reportes.");
			return false;
		}
		Correo correo = new Correo();
		// Sin tildes: el asunto no viaja en UTF-8.
		correo.setAsunto("HORAS DE MEDIO TIEMPO - SEMANA DEL " + inicio + " AL " + inicio.plusDays(6));
		correo.setContrasena(cuenta.getClaveCorreo());
		correo.setUsuarioCorreo(cuenta.getCuentaCorreo());
		correo.setMensaje(RegistroHorasCtrl.informe(inicio,
				RegistroHorasDAO.personasConRol(RegistroHorasCtrl.ROL_REGISTRA),
				RegistroHorasDAO.entre(inicio, inicio.plusDays(6))));
		return new ControladorEnvioCorreo(correo, correos).enviarCorreo();
	}
}
