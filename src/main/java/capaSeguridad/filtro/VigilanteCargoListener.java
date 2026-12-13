package capaSeguridad.filtro;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

import org.apache.log4j.Logger;

import utilidadesCC.VigilanteCargo;

/**
 * Arranca con la aplicacion el reloj que avisa las ordenes de Rappi Cargo sin repartidor, y lo
 * apaga al descargarla para que un redespliegue no deje dos corriendo.
 */
@WebListener
public class VigilanteCargoListener implements ServletContextListener {

	@Override
	public void contextInitialized(final ServletContextEvent sce) {
		try {
			final String ctxPath = sce.getServletContext() != null ? sce.getServletContext().getContextPath() : "";
			if (ctxPath != null && !ctxPath.isEmpty() && !"/ProyectoPizzaAmericana".equals(ctxPath)) {
				Logger.getLogger("log_file").info(
						"VigilanteCargoListener omitido en contexto secundario: " + ctxPath);
				return;
			}
			VigilanteCargo.arrancar();
		} catch (final Throwable t) {
			Logger.getLogger("log_file").error("VigilanteCargoListener.contextInitialized: " + t.toString());
		}
	}

	@Override
	public void contextDestroyed(final ServletContextEvent sce) {
		try {
			final String ctxPath = sce.getServletContext() != null ? sce.getServletContext().getContextPath() : "";
			if (ctxPath != null && !ctxPath.isEmpty() && !"/ProyectoPizzaAmericana".equals(ctxPath)) {
				return;
			}
			VigilanteCargo.detener();
		} catch (final Throwable t) {
			Logger.getLogger("log_file").error("VigilanteCargoListener.contextDestroyed: " + t.toString());
		}
	}
}
