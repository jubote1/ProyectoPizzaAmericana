package utilidadesCC;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;

import capaControladorCC.SemaforoRappiCargoCtrl;

/**
 * Cada minuto revisa las ordenes de Rappi Cargo que siguen sin repartidor y
 * avisa al equipo, aunque nadie tenga abierta la pantalla de Cargo.
 */
public class VigilanteCargo {

	private static final int SEGUNDOS_ENTRE_REVISIONES = 60;

	private static ScheduledExecutorService reloj = null;

	private VigilanteCargo() {
	}

	public static synchronized void arrancar() {
		if (reloj != null && !reloj.isShutdown()) {
			return;
		}
		reloj = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
			public Thread newThread(final Runnable r) {
				final Thread hilo = new Thread(r, "vigilante-cargo");
				hilo.setDaemon(true);
				return (hilo);
			}
		});
		//Todo envuelto: una excepcion sin capturar cancelaria el reloj para siempre.
		reloj.scheduleWithFixedDelay(new Runnable() {
			public void run() {
				try {
					SemaforoRappiCargoCtrl.avisarSinRepartidor();
				} catch (final Throwable t) {
					Logger.getLogger("log_file").error("VigilanteCargo: fallo la revision, " + t.toString());
				}
			}
		}, 60, SEGUNDOS_ENTRE_REVISIONES, TimeUnit.SECONDS);
		Logger.getLogger("log_file").info("VigilanteCargo: reloj de ordenes sin repartidor arrancado.");
	}

	public static synchronized void detener() {
		if (reloj != null) {
			reloj.shutdownNow();
			reloj = null;
		}
	}
}
