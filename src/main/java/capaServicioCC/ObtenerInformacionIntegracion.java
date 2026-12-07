package capaServicioCC;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * CERRADO el 2026-12-07. Responde 403 siempre.
 *
 * POR QUE
 *
 * Entregaba, SIN SESION y con CORS abierto, el access_token, el refresh_token y el client_id de
 * cualquier integracion de la tabla integracion_crm (BREVO, KOMMO, RAPPI, SALES, ULTRAMSG...) a
 * quien pusiera el nombre en la URL. Ademas los imprimia en catalina.out en cada llamada, y el
 * nombre iba pegado al SQL (inyectable).
 *
 * Se busco quien lo usa (pantallas del central, Servicios, proyectos de Eclipse y del POS): NADIE.
 * El central lee esos tokens directo del DAO (IntegracionCRMDAO.obtenerInformacionIntegracion), sin
 * pasar por aqui. Por eso se cierra en vez de ponerle sesion.
 *
 * Si alguien legitimo lo necesitaba, aparece en el log como
 *   ObtenerInformacionIntegracion CERRADO|ip|referer
 * y se resuelve dandole lo que necesita por otro camino, nunca los tokens.
 *
 * Los tokens estuvieron expuestos: ver en la traza (TRAZASVC) si alguien lo llamo y, si fue asi,
 * renovarlos en cada plataforma.
 */
@WebServlet("/ObtenerInformacionIntegracion")
public class ObtenerInformacionIntegracion extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public ObtenerInformacionIntegracion() {
		super();
	}

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String ip = request.getHeader("X-Forwarded-For");
		if (ip != null && ip.trim().length() > 0) {
			ip = ip.substring(ip.lastIndexOf(',') + 1).trim();
		} else {
			ip = request.getRemoteAddr();
		}
		String referer = request.getHeader("Referer");
		if (referer != null && referer.indexOf('?') > 0) {
			referer = referer.substring(0, referer.indexOf('?'));
		}
		System.out.println("ObtenerInformacionIntegracion CERRADO|" + ip + "|" + referer);
		response.sendError(HttpServletResponse.SC_FORBIDDEN);
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}

}
