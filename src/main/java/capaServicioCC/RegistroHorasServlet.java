package capaServicioCC;

import java.io.IOException;
import java.time.LocalDate;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;
import org.json.simple.JSONObject;

import capaControladorCC.RegistroHorasCtrl;
import capaDAOCC.RegistroHorasDAO;
import capaModeloCC.Usuario;

/**
 * Las horas propias de quien esta en sesion: GET las lista, POST registra o
 * borra una que no se haya revisado. El usuario sale de la sesion, nunca de un
 * parametro.
 */
@WebServlet("/RegistroHorasMT")
public class RegistroHorasServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	/** null si no puede entrar; en ese caso ya quedo respondido. */
	private static Usuario autorizado(HttpServletRequest request, HttpServletResponse response) throws IOException {
		response.setContentType("application/json; charset=UTF-8");
		HttpSession sesion = request.getSession(false);
		Object usuario = sesion == null ? null : sesion.getAttribute("usuario");
		if (!(usuario instanceof Usuario)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("{\"error\":\"Vuelva a iniciar sesión.\"}");
			return null;
		}
		if (!RegistroHorasCtrl.puedeRegistrar(((Usuario) usuario).getId())) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.getWriter().write("{\"error\":\"Su usuario no registra horas.\"}");
			return null;
		}
		return (Usuario) usuario;
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Usuario usuario = autorizado(request, response);
		if (usuario == null) {
			return;
		}
		try {
			response.getWriter().write(RegistroHorasCtrl.aJSON(RegistroHorasDAO.delUsuario(usuario.getId(),
					LocalDate.now(RegistroHorasCtrl.ZONA).minusDays(45))).toJSONString());
		} catch (Exception e) {
			Logger.getLogger("log_file").error("RegistroHorasServlet: " + e);
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("{\"error\":\"No se pudieron consultar las horas.\"}");
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
		request.setCharacterEncoding("UTF-8");
		Usuario usuario = autorizado(request, response);
		if (usuario == null) {
			return;
		}
		String razon;
		try {
			if ("borrar".equals(request.getParameter("accion"))) {
				boolean borrado = RegistroHorasDAO.borrarPendiente(
						Integer.parseInt(request.getParameter("idregistro")), usuario.getId());
				razon = borrado ? null : "Ese turno ya fue revisado y no se puede borrar.";
			} else {
				razon = new RegistroHorasCtrl().registrar(usuario.getId(), request.getParameter("fecha"),
						request.getParameter("ingreso"), request.getParameter("salida"),
						request.getParameter("observacion"));
			}
		} catch (Exception e) {
			Logger.getLogger("log_file").error("RegistroHorasServlet: " + e);
			razon = "No se pudo completar. Intente de nuevo.";
		}
		JSONObject respuesta = new JSONObject();
		respuesta.put("ok", razon == null);
		respuesta.put("mensaje", razon);
		response.getWriter().write(respuesta.toJSONString());
	}
}
