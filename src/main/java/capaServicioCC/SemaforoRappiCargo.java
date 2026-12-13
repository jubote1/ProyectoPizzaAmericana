package capaServicioCC;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.SemaforoRappiCargoCtrl;

/**
 * Semaforo de Rappi Cargo para la pantalla de Cargo.
 *
 * Ruta: /ProyectoPizzaAmericana/SemaforoRappiCargo   Metodos: GET, POST (doGet delega en doPost).
 * Tipo: Consulta (deja anotada la consulta).  Acceso: con sesion del central.
 * Recibe: accion = consultar (idpedido, o idtienda + numposheader; latitud, longitud, direccion)
 *         o accion = esperando (idtienda, 0 para todas).
 * Sistemas externos: Rappi Cargo (v3/order-validate, que no crea nada).
 */
@WebServlet("/SemaforoRappiCargo")
public class SemaforoRappiCargo extends HttpServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doPost(request, response);
	}

	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setCharacterEncoding("UTF-8");
		response.setContentType("application/json;charset=UTF-8");

		final HttpSession sesion = request.getSession(false);
		if (sesion == null || sesion.getAttribute("usuario") == null) {
			//Sin sesion la pantalla sigue como antes: el semaforo no es un requisito.
			response.getWriter().write("{\"activo\":false,\"ordenes\":[]}");
			return;
		}
		final String usuario = String.valueOf(sesion.getAttribute("usuario"));

		if ("esperando".equals(request.getParameter("accion"))) {
			response.getWriter().write(SemaforoRappiCargoCtrl.esperando(entero(request.getParameter("idtienda"))));
			return;
		}
		response.getWriter().write(SemaforoRappiCargoCtrl.consultar(entero(request.getParameter("idpedido")),
				entero(request.getParameter("idtienda")), entero(request.getParameter("numposheader")),
				decimal(request.getParameter("latitud")), decimal(request.getParameter("longitud")),
				request.getParameter("direccion"), usuario));
	}

	private static int entero(final String texto) {
		try {
			return (Integer.parseInt(texto.trim()));
		} catch (final Exception e) {
			return (0);
		}
	}

	private static double decimal(final String texto) {
		try {
			return (Double.parseDouble(texto.trim()));
		} catch (final Exception e) {
			return (0);
		}
	}
}
