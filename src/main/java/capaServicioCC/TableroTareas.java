package capaServicioCC;

import java.io.IOException;
import java.util.List;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;
import org.json.simple.JSONObject;

import capaControladorCC.TableroTareasCtrl;
import capaDAOCC.TableroTareasDAO;
import capaModeloCC.TareaTablero;
import capaModeloCC.Usuario;

/**
 * Tablero de tareas del equipo.
 *
 * GET sin accion devuelve el tablero completo; GET con accion=notas devuelve
 * las anotaciones de una tarjeta. POST crea, actualiza, mueve, anota o borra.
 *
 * Quien entra sale SIEMPRE de la sesion, nunca de un parametro: el autor de
 * una anotacion tiene que ser quien la escribio y no quien diga el navegador.
 */
@WebServlet("/TableroTareas")
public class TableroTareas extends HttpServlet {
	private static final long serialVersionUID = 1L;

	/** null si no puede entrar; en ese caso ya quedo respondido. */
	private static Usuario autorizado(final HttpServletRequest request, final HttpServletResponse response)
			throws IOException {
		response.setContentType("application/json; charset=UTF-8");
		final HttpSession sesion = request.getSession(false);
		final Object usuario = sesion == null ? null : sesion.getAttribute("usuario");
		if (!(usuario instanceof Usuario)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.getWriter().write("{\"error\":\"Vuelva a iniciar sesión.\"}");
			return (null);
		}
		return ((Usuario) usuario);
	}

	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response) throws IOException {
		if (autorizado(request, response) == null) {
			return;
		}
		try {
			if ("notas".equals(request.getParameter("accion"))) {
				response.getWriter().write(TableroTareasCtrl
						.notas(TableroTareasCtrl.entero(request.getParameter("idtarea"))).toJSONString());
			} else {
				response.getWriter().write(TableroTareasCtrl.tablero().toJSONString());
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("TableroTareas: " + e);
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			response.getWriter().write("{\"error\":\"No se pudo consultar el tablero.\"}");
		}
	}

	@SuppressWarnings("unchecked")
	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response) throws IOException {
		request.setCharacterEncoding("UTF-8");
		final Usuario usuario = autorizado(request, response);
		if (usuario == null) {
			return;
		}

		final StringBuilder razon = new StringBuilder();
		Integer idNuevo = null;
		try {
			final String accion = request.getParameter("accion");
			if ("mover".equals(accion)) {
				mover(request, razon);
			} else if ("nota".equals(accion)) {
				anotar(request, usuario, razon);
			} else if ("borrar".equals(accion)) {
				if (!TableroTareasDAO.borrar(TableroTareasCtrl.entero(request.getParameter("idtarea")))) {
					razon.append("Esa tarea ya no existe.");
				}
			} else {
				idNuevo = guardar(request, usuario, razon);
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("TableroTareas: " + e);
			razon.setLength(0);
			razon.append("No se pudo completar. Intente de nuevo.");
		}

		final JSONObject respuesta = new JSONObject();
		respuesta.put("ok", Boolean.valueOf(razon.length() == 0));
		respuesta.put("mensaje", razon.length() == 0 ? null : razon.toString());
		if (idNuevo != null) {
			respuesta.put("idtarea", idNuevo);
		}
		response.getWriter().write(respuesta.toJSONString());
	}

	/** Crea o actualiza. Devuelve el id cuando la acaba de crear. */
	private static Integer guardar(final HttpServletRequest request, final Usuario usuario, final StringBuilder razon)
			throws Exception {
		final TareaTablero tarea = TableroTareasCtrl.desdeParametros(request.getParameter("idtarea"),
				request.getParameter("titulo"), request.getParameter("descripcion"),
				request.getParameter("idestado"), request.getParameter("idpersona"),
				request.getParameter("solicitante"), request.getParameter("compromiso"), razon);
		if (tarea == null) {
			return (null);
		}
		if (tarea.getIdTarea() > 0) {
			if (!TableroTareasDAO.actualizar(tarea)) {
				razon.append("Esa tarea ya no existe.");
			}
			return (null);
		}
		if (tarea.getIdEstado() <= 0) {
			razon.append("Falta decir en qué columna va la tarea.");
			return (null);
		}
		return (Integer.valueOf(TableroTareasDAO.crear(tarea, usuario.getId())));
	}

	private static void mover(final HttpServletRequest request, final StringBuilder razon) throws Exception {
		final int idTarea = TableroTareasCtrl.entero(request.getParameter("idtarea"));
		final int idEstado = TableroTareasCtrl.entero(request.getParameter("idestado"));
		if (idTarea <= 0 || idEstado <= 0) {
			razon.append("No se entendió a dónde mover la tarea.");
			return;
		}
		final List<Integer> orden = TableroTareasCtrl.listaDeIds(request.getParameter("orden"));
		if (!TableroTareasDAO.mover(idTarea, idEstado, orden)) {
			razon.append("Esa tarea ya no existe.");
		}
	}

	private static void anotar(final HttpServletRequest request, final Usuario usuario, final StringBuilder razon)
			throws Exception {
		final int idTarea = TableroTareasCtrl.entero(request.getParameter("idtarea"));
		final String texto = TableroTareasCtrl.textoNota(request.getParameter("texto"), razon);
		if (texto == null) {
			return;
		}
		if (!TableroTareasDAO.agregarNota(idTarea, texto, usuario.getNombreLargo(), usuario.getId())) {
			razon.append("Esa tarea ya no existe.");
		}
	}
}
