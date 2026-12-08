package capaServicioCC;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * CERRADO el 2026-12-08. Responde 403 siempre.
 *
 * POR QUE
 *
 * Era la entrada de pedidos de la tienda virtual VIEJA (WooCommerce, el JSON trae "order_key":"wc_order_...").
 * Creaba pedidos reales, clientes y detalle SIN NINGUNA autenticacion y con CORS abierto: cualquiera en
 * internet podia meter pedidos a las tiendas.
 *
 * Uso medido el 2026-12-08 en pizzaamericana.log_pedido_virtual (cada llamada deja ahi su JSON): el ultimo
 * pedido entro el 2021-01-20. Ninguno en casi 6 anos. Ninguna pantalla, ni Servicios, ni el POS lo llaman.
 * La tienda virtual de hoy es GloriaFood/Kuno y entra por otro servicio (InsertarPedidoTiendaVirtualKuno),
 * que no se toca.
 *
 * Si alguien lo llamara, aparece en catalina.out como
 *   InsertarPedidoTiendaVirtual CERRADO|ip|referer
 * El codigo que hacia el trabajo sigue en PedidoCtrl.insertarPedidoTiendaVirtual, por si hubiera que
 * volver atras (bastaria con restaurar este archivo desde git).
 */
@WebServlet("/InsertarPedidoTiendaVirtual")
public class InsertarPedidoTiendaVirtual extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public InsertarPedidoTiendaVirtual() {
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
		System.out.println("InsertarPedidoTiendaVirtual CERRADO|" + ip + "|" + referer);
		response.sendError(HttpServletResponse.SC_FORBIDDEN);
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
