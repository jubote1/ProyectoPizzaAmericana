package capaServicioCC;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.FacturacionErroresCtrl;

/**
 * El cruce contra la DIAN y los errores de facturacion por tramitar de un mes.
 *
 * Ruta: /ProyectoPizzaAmericana/ConsultarErroresFacturacion   Metodo: GET.  Acceso: exige sesion.
 * Recibe: mes (aaaa-mm), dia (corte opcional) y anteriores=S.  Lee: dian_documento, facturacion_pendiente, facturacion_tramite,
 * factura_electronica_generada, nota_credito_electronica_generada (datamart).
 */
@WebServlet("/ConsultarErroresFacturacion")
public class ConsultarErroresFacturacion extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json; charset=UTF-8");
		final HttpSession sesion = request.getSession(false);
		if (sesion == null || sesion.getAttribute("usuario") == null) {
			response.getWriter().write("{\"error\":\"La sesion vencio: vuelva a ingresar.\"}");
			return;
		}
		final String corte = request.getParameter("dia");
		response.getWriter().write(FacturacionErroresCtrl.consultar(request.getParameter("mes"),
				corte != null && corte.matches("^[0-9]{1,2}$") ? Integer.parseInt(corte) : 0,
				"S".equals(request.getParameter("anteriores"))));
	}
}
