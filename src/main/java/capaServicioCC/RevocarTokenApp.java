package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;

import capaControladorCC.TokenAppCtrl;
import capaModeloCC.Usuario;

/**
 * Saca a una persona de la app movil: revoca su token.
 *
 * Ruta: /ProyectoPizzaAmericana/RevocarTokenApp   Metodos: POST unicamente.
 * Tipo: Modifica datos.  Acceso: RESTRINGIDO al rol "Superadministrador".
 * Recibe (form): idtoken (entero).
 * Devuelve: application/json; claves: resultado, mensaje.
 * Escribe: app_token (UPDATE revocado).
 *
 * Es POST a proposito: un GET quedaria en el historial del navegador y en el log de
 * accesos, y bastaria abrir una URL para sacar a alguien en mitad de un turno.
 *
 * Queda escrito en el log quien revoco a quien, y tambien en la fila (revocado_por).
 *
 * Escrito el 2026-12-09.
 */
@WebServlet("/RevocarTokenApp")
public class RevocarTokenApp extends HttpServlet {

	private static final long serialVersionUID = 1L;

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json; charset=UTF-8");
		response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
		response.getWriter().write("{\"resultado\":\"error\",\"mensaje\":\"Use POST.\"}");
	}

	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setContentType("application/json; charset=UTF-8");
		response.setCharacterEncoding("UTF-8");
		final PrintWriter out = response.getWriter();
		final Logger logger = Logger.getLogger("log_file");

		final HttpSession sesion = request.getSession(false);
		if (sesion == null || !(sesion.getAttribute("usuario") instanceof Usuario)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.write("{\"resultado\":\"error\",\"mensaje\":\"Sesion no valida. Vuelva a ingresar.\"}");
			return;
		}
		final Usuario usuario = (Usuario) sesion.getAttribute("usuario");
		if (!TokenAppCtrl.puedeAdministrar(usuario.getId())) {
			out.write("{\"resultado\":\"error\",\"mensaje\":\"No tiene permiso para hacer esto.\"}");
			return;
		}

		int idToken = 0;
		try {
			idToken = Integer.parseInt(String.valueOf(request.getParameter("idtoken")).trim());
		} catch (final Exception e) {
			idToken = 0;
		}
		logger.info("APPTOKEN|revocar|idtoken=" + idToken + "|quien=" + usuario.getNombreUsuario());
		out.write(TokenAppCtrl.revocar(idToken, usuario.getNombreUsuario()));
	}
}
