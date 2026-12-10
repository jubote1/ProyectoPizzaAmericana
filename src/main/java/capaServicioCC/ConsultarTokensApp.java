package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.TokenAppCtrl;
import capaModeloCC.Usuario;

/**
 * Los tokens vivos de las apps moviles, para la pantalla de administracion.
 *
 * Ruta: /ProyectoPizzaAmericana/ConsultarTokensApp   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Consulta.  Acceso: RESTRINGIDO al rol "Superadministrador".
 * Recibe (query/form): historico (S para incluir vencidos y revocados de 7 dias).
 * Devuelve: application/json; claves: resultado, resumen, tokens.
 * Lee: app_token, tienda, usuario_rol, rol.
 *
 * El token nunca sale de aqui, ni siquiera su huella: la pantalla no lo necesita, y lo
 * que no se muestra no se filtra.
 *
 * Escrito el 2026-12-09.
 */
@WebServlet("/ConsultarTokensApp")
public class ConsultarTokensApp extends HttpServlet {

	private static final long serialVersionUID = 1L;

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json; charset=UTF-8");
		response.setCharacterEncoding("UTF-8");
		final PrintWriter out = response.getWriter();

		final HttpSession sesion = request.getSession(false);
		if (sesion == null || !(sesion.getAttribute("usuario") instanceof Usuario)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.write("{\"resultado\":\"error\",\"mensaje\":\"Sesion no valida. Vuelva a ingresar.\"}");
			return;
		}
		final Usuario usuario = (Usuario) sesion.getAttribute("usuario");
		if (!TokenAppCtrl.puedeAdministrar(usuario.getId())) {
			//Se responde lo mismo que si no existiera: no hay por que confirmarle a
			//quien no debe entrar que la pantalla existe.
			out.write("{\"resultado\":\"error\",\"mensaje\":\"No tiene permiso para ver esta informacion.\"}");
			return;
		}

		final boolean historico = "S".equalsIgnoreCase(String.valueOf(request.getParameter("historico")));
		out.write(TokenAppCtrl.listar(!historico));
	}

	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
