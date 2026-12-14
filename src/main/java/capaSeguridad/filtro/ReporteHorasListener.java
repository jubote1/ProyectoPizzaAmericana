package capaSeguridad.filtro;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

import org.apache.log4j.Logger;

import utilidadesCC.ProgramadorReporteHoras;

/**
 * Arranca con la aplicacion el reloj del informe semanal de horas de medio tiempo, y lo
 * apaga al descargarla para que un redespliegue no deje dos corriendo.
 */
@WebListener
public class ReporteHorasListener implements ServletContextListener {

	@Override
	public void contextInitialized(final ServletContextEvent sce) {
		try {
			final String ctxPath = sce.getServletContext() != null ? sce.getServletContext().getContextPath() : "";
			if (ctxPath != null && !ctxPath.isEmpty() && !"/ProyectoPizzaAmericana".equals(ctxPath)) {
				Logger.getLogger("log_file").info(
						"ReporteHorasListener omitido en contexto secundario: " + ctxPath);
				return;
			}
			ProgramadorReporteHoras.arrancar();
		} catch (final Throwable t) {
			Logger.getLogger("log_file").error("ReporteHorasListener.contextInitialized: " + t.toString());
		}
	}

	@Override
	public void contextDestroyed(final ServletContextEvent sce) {
		try {
			final String ctxPath = sce.getServletContext() != null ? sce.getServletContext().getContextPath() : "";
			if (ctxPath != null && !ctxPath.isEmpty() && !"/ProyectoPizzaAmericana".equals(ctxPath)) {
				return;
			}
			ProgramadorReporteHoras.detener();
		} catch (final Throwable t) {
			Logger.getLogger("log_file").error("ReporteHorasListener.contextDestroyed: " + t.toString());
		}
	}
}
