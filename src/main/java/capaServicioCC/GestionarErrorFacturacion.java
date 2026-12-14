package capaServicioCC;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.FacturacionErroresCtrl;
import capaModeloCC.Usuario;

/**
 * Tramita un error de facturacion.
 *
 * Ruta: /ProyectoPizzaAmericana/GestionarErrorFacturacion   Metodo: POST.  Acceso: exige sesion.
 * accion=guardar: clave, estado, nota.  accion=reintentar: idtienda, pedido (lo pone en la cola de facturacion de la
 * tienda).
 */
@WebServlet("/GestionarErrorFacturacion")
public class GestionarErrorFacturacion extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setContentType("application/json; charset=UTF-8");
		final HttpSession sesion = request.getSession(false);
		final Object usuario = sesion == null ? null : sesion.getAttribute("usuario");
		if (!(usuario instanceof Usuario)) {
			response.getWriter().write("{\"error\":\"La sesion vencio: vuelva a ingresar.\"}");
			return;
		}
		final String nombre = ((Usuario) usuario).getNombreUsuario();
		final String accion = request.getParameter("accion");
		final String respuesta;
		if ("reintentar".equals(accion)) {
			respuesta = FacturacionErroresCtrl.reintentar(numero(request.getParameter("idtienda")),
					numero(request.getParameter("pedido")), nombre);
		} else {
			respuesta = FacturacionErroresCtrl.guardarTramite(request.getParameterValues("clave"),
					request.getParameter("estado"), request.getParameter("nota"), nombre);
		}
		response.getWriter().write(respuesta);
	}

	private static int numero(final String texto) {
		return texto != null && texto.matches("^[0-9]{1,9}$") ? Integer.parseInt(texto) : 0;
	}
}
