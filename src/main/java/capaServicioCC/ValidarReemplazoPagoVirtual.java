package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.google.gson.Gson;

import capaDAOCC.ReemplazoPagoVirtualDAO;

/**
 * Valida en linea si un pedido origen tiene Pago Virtual aprobado (Wompi) y
 * cumple las condiciones para respaldar el pago de un pedido nuevo/reenvio de reemplazo.
 */
@WebServlet("/ValidarReemplazoPagoVirtual")
public class ValidarReemplazoPagoVirtual extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Gson GSON = new Gson();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json;charset=UTF-8");
		request.setCharacterEncoding("UTF-8");

		int idPedidoOrigen = parseIntSafe(request.getParameter("idpedidoorigen"));
		int idPedidoNuevo = parseIntSafe(request.getParameter("idpedido"));
		double montoNuevo = parseDoubleSafe(request.getParameter("monto"));
		if (montoNuevo <= 0) {
			montoNuevo = parseDoubleSafe(request.getParameter("valortotal"));
		}

		ReemplazoPagoVirtualDAO.ResultadoValidacion r =
				ReemplazoPagoVirtualDAO.validarOrigen(null, idPedidoOrigen, montoNuevo, idPedidoNuevo);

		Map<String, Object> resp = new HashMap<String, Object>();
		resp.put("valido", r.valido);
		resp.put("mensaje", r.mensaje);
		resp.put("idPedidoOrigen", r.idPedidoOrigen);
		resp.put("idTiendaOrigen", r.idTiendaOrigen);
		resp.put("tiendaOrigen", r.nombreTiendaOrigen);
		resp.put("clienteOrigen", r.nombreClienteOrigen);
		resp.put("valorOrigen", r.valorOrigen);
		resp.put("idLinkOrigen", r.idLinkOrigen);
		resp.put("tipoPago", r.tipoPago);
		resp.put("estadoOrigen", r.idEstadoOrigen);

		PrintWriter out = response.getWriter();
		out.write(GSON.toJson(resp));
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}

	private int parseIntSafe(String raw) {
		try {
			return (raw != null && !raw.trim().isEmpty()) ? Integer.parseInt(raw.trim()) : 0;
		} catch (Exception e) {
			return 0;
		}
	}

	private double parseDoubleSafe(String raw) {
		try {
			return (raw != null && !raw.trim().isEmpty()) ? Double.parseDouble(raw.trim()) : 0.0;
		} catch (Exception e) {
			return 0.0;
		}
	}
}
