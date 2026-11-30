package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import conexionCC.ConexionBaseDatos;

/**
 * Consulta de pedidos duplicados registrados hoy para un cliente / teléfono específico.
 * Utilizado de forma exclusiva por la nueva pantalla de toma de pedidos (TomaPedidosPOS.html)
 * para alertar al asesor al consultar un cliente o antes de despachar a tienda.
 *
 * Mapeo:
 *   - GET /api/motor/pedidos-duplicados?telefono=...&idcliente=...
 *   - GET /ValidarPedidosDuplicadosPOS?telefono=...&idcliente=...
 */
@WebServlet({ "/api/motor/pedidos-duplicados", "/ValidarPedidosDuplicadosPOS" })
public class ValidarPedidosDuplicadosPOS extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public ValidarPedidosDuplicadosPOS() {
		super();
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json;charset=UTF-8");

		String tel = request.getParameter("telefono");
		String strIdCli = request.getParameter("idcliente");
		int idCliente = 0;
		try {
			if (strIdCli != null && !strIdCli.trim().isEmpty()) {
				idCliente = Integer.parseInt(strIdCli.trim());
			}
		} catch (Exception e) {}

		JSONObject respuesta = new JSONObject();
		JSONArray arrPedidos = new JSONArray();
		String limpioTel = (tel != null) ? tel.trim() : "";

		if (!limpioTel.isEmpty() || idCliente > 0) {
			ConexionBaseDatos con = new ConexionBaseDatos();
			try (Connection con1 = con.obtenerConexionBDPrincipal()) {
				String sql = "SELECT a.idpedido, TIME(a.fechainsercion) as hora, a.total_neto, coalesce(t.nombre, 'Sin Tienda') as tienda, "
						+ "a.idestadopedido, coalesce(ep.descripcion, 'En proceso') as estado, b.nombre, b.telefono, b.telefono_celular "
						+ "FROM pizzaamericana.pedido a "
						+ "JOIN pizzaamericana.cliente b ON a.idcliente = b.idcliente "
						+ "LEFT JOIN pizzaamericana.tienda t ON t.idtienda = a.idtienda "
						+ "LEFT JOIN pizzaamericana.estado_pedido ep ON ep.idestadopedido = a.idestadopedido "
						+ "WHERE a.fechapedido = CURDATE() "
						+ "AND a.idestadopedido <> 4 "
						+ "AND ((b.telefono = ? AND b.telefono <> '') OR (b.telefono_celular = ? AND b.telefono_celular <> '') "
						+ (idCliente > 0 ? " OR a.idcliente = " + idCliente : "") + ") "
						+ "ORDER BY a.idpedido DESC";

				try (PreparedStatement ps = con1.prepareStatement(sql)) {
					ps.setString(1, limpioTel);
					ps.setString(2, limpioTel);
					try (ResultSet rs = ps.executeQuery()) {
						while (rs.next()) {
							JSONObject p = new JSONObject();
							p.put("idpedido", rs.getInt("idpedido"));
							p.put("hora", rs.getString("hora") != null ? rs.getString("hora") : "");
							p.put("total", rs.getDouble("total_neto"));
							p.put("tienda", rs.getString("tienda"));
							p.put("idestado", rs.getInt("idestadopedido"));
							p.put("estado", rs.getString("estado"));
							p.put("cliente", rs.getString("nombre"));
							arrPedidos.add(p);
						}
					}
				}
			} catch (Exception e) {
				org.apache.log4j.Logger.getLogger("log_file").error("Error en ValidarPedidosDuplicadosPOS: " + e.getMessage());
			}
		}

		respuesta.put("cantidad", arrPedidos.size());
		respuesta.put("pedidos", arrPedidos);

		PrintWriter out = response.getWriter();
		out.write(respuesta.toJSONString());
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
