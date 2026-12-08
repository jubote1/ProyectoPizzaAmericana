package capaServicioCC;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;

import capaControladorCC.CorreoPQRS;
import capaDAOCC.SolicitudPQRSDAO;


/**
 * Servicio que dispara la encuesta de satisfaccion de una PQRS: manda un correo a la lista fija
 * PARSERENCUESTAFINALPQRS (un lector automatico que le envia la encuesta al celular) e invoca
 * CorreoPQRS.correoEncuestaPqrs.
 *
 * Ruta: /ProyectoPizzaAmericana/CorreoEncuestaPqrs   Metodos: POST.
 * Tipo: Modifica datos.  Acceso: SESION (desde el 2026-12-08).
 * Recibe (query/form): idpqrs (integer), cliente (string), correo (string), telefono (string).
 * Devuelve: JSON {success, message}. Sin sesion: 401 con success=false.
 * Lee: parametros, parametros_correo, solicitudPQRS.
 * Escribe: solicitudpqrs (UPDATE envio_encuesta).
 * Sistemas externos: Correo SMTP, Gmail.
 *
 * Seguridad (2026-12-08): antes era publico y con CORS abierto. Cualquiera, sin entrar al central,
 * podia hacer que se le mandara una encuesta a nombre de Pizza Americana a cualquier celular, con un
 * nombre y un correo inventados que ademas iban sin escapar dentro del HTML del correo. Ahora exige
 * sesion, que la PQRS exista y un celular colombiano (3 + 9 digitos, lo mismo que pide la pantalla).
 * El unico llamador es la pantalla de PQRS (js/modificarpqrs.js), que trabaja con sesion.
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha CorreoEncuestaPqrs.
 */
@WebServlet("/CorreoEncuestaPqrs")

public class CorreoEncuestaPqrs extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public CorreoEncuestaPqrs() {
		super();
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
	        throws ServletException, IOException {
	    request.setCharacterEncoding("UTF-8");
	    response.setCharacterEncoding("UTF-8");
	    response.setContentType("application/json");

	    HttpSession sesion = request.getSession(false);
	    if (sesion == null || !(sesion.getAttribute("usuario") instanceof capaModeloCC.Usuario)) {
	        response.setStatus(401);
	        response.getWriter().write(error("SIN_SESION", "Su sesión venció. Vuelva a entrar al sistema."));
	        return;
	    }

	    String cliente = recortar(request.getParameter("cliente"), 120);
	    String correo = recortar(request.getParameter("correo"), 120);
	    String telefono = recortar(request.getParameter("telefono"), 20);
	    int idpqrs = parseIntSafe(request, "idpqrs");

	    if (!telefono.matches("3\\d{9}")) {
	        response.setStatus(400);
	        response.getWriter().write(error("TELEFONO", "El teléfono debe empezar por 3 y tener 10 dígitos."));
	        return;
	    }
	    if (!SolicitudPQRSDAO.existeSolicitudPQRS(idpqrs)) {
	        response.setStatus(400);
	        response.getWriter().write(error("PQRS", "La PQRS " + idpqrs + " no existe."));
	        return;
	    }
	    String usuario = ((capaModeloCC.Usuario) sesion.getAttribute("usuario")).getNombreUsuario();
	    Logger.getLogger("log_file").info("CorreoEncuestaPqrs| pqrs=" + idpqrs + " usuario=" + usuario);

	    CorreoPQRS respuestaPqrs = new CorreoPQRS();
	    String respuesta = respuestaPqrs.correoEncuestaPqrs(html(correo), html(cliente), telefono, idpqrs);
	    response.getWriter().write(respuesta);
	}

	private static String error(String codigo, String mensaje) {
		org.json.JSONObject json = new org.json.JSONObject();
		json.put("success", false);
		json.put("codigo", codigo);
		json.put("message", mensaje);
		return json.toString();
	}

	private static String recortar(String valor, int maximo) {
		if (valor == null) {
			return "";
		}
		String limpio = valor.trim();
		return limpio.length() > maximo ? limpio.substring(0, maximo) : limpio;
	}

	/** El nombre y el correo van dentro del cuerpo HTML del correo: se escapan. */
	private static String html(String valor) {
		return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
				.replace("\"", "&quot;").replace("'", "&#39;");
	}

	// Métodos auxiliares de parseo seguro
	private int parseIntSafe(HttpServletRequest request, String paramName) {
		try {
			return Integer.parseInt(request.getParameter(paramName));
		} catch (Exception e) {
			return 0;
		}
	}


}
