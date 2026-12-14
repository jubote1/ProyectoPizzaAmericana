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
 * GET: los turnos por aprobar y los de una semana (parametro "lunes"). POST:
 * aprueba o rechaza los turnos de "ids".
 */
@WebServlet("/AprobacionHorasMT")
public class AprobacionHorasServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	private static Usuario autorizado(HttpServletRequest request, HttpServletResponse response) throws IOException {
		response.setContentType("application/json; charset=UTF-8");
		HttpSession sesion = request.getSession(false);
		Object usuario = sesion == null ? null : sesion.getAttribute("usuario");
		if (!(usuario instanceof Usuario)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("{\"error\":\"Vuelva a iniciar sesión.\"}");
			return null;
		}
		if (!RegistroHorasCtrl.puedeAprobar(((Usuario) usuario).getId())) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.getWriter().write("{\"error\":\"Su usuario no aprueba horas.\"}");
			return null;
		}
		return (Usuario) usuario;
	}

	@SuppressWarnings("unchecked")
	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (autorizado(request, response) == null) {
			return;
		}
		try {
			LocalDate hoy = LocalDate.now(RegistroHorasCtrl.ZONA);
			String pedido = request.getParameter("lunes");
			LocalDate lunes = pedido == null || pedido.isEmpty() ? RegistroHorasCtrl.semanaAnterior(hoy).plusWeeks(1)
					: LocalDate.parse(pedido);
			JSONObject respuesta = new JSONObject();
			respuesta.put("lunes", lunes.toString());
			respuesta.put("pendientes", RegistroHorasCtrl.aJSON(RegistroHorasDAO.pendientes()));
			respuesta.put("semana", RegistroHorasCtrl.aJSON(RegistroHorasDAO.entre(lunes, lunes.plusDays(6))));
			response.getWriter().write(respuesta.toJSONString());
		} catch (Exception e) {
			Logger.getLogger("log_file").error("AprobacionHorasServlet: " + e);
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
		String estado = request.getParameter("estado");
		String motivo = RegistroHorasCtrl.recortar(request.getParameter("motivo"));
		JSONObject respuesta = new JSONObject();
		int cambiados = 0;
		String razon = null;
		if (!"APROBADO".equals(estado) && !"RECHAZADO".equals(estado)) {
			razon = "Decisión no válida.";
		} else if ("RECHAZADO".equals(estado) && motivo == null) {
			razon = "Escriba por qué lo rechaza.";
		} else {
			try {
				for (String id : request.getParameter("ids").split(",")) {
					cambiados += RegistroHorasDAO.decidir(Integer.parseInt(id.trim()), estado, usuario.getId(),
							"RECHAZADO".equals(estado) ? motivo : null);
				}
				if (cambiados == 0) {
					razon = "No se cambió ningún turno (nadie puede aprobar sus propias horas).";
				}
			} catch (Exception e) {
				razon = "No se pudo completar. Intente de nuevo.";
			}
		}
		respuesta.put("ok", razon == null);
		respuesta.put("mensaje", razon);
		respuesta.put("cambiados", cambiados);
		response.getWriter().write(respuesta.toJSONString());
	}
}
