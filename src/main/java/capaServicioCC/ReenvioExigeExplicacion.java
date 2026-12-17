package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaDAOCC.PedidoDAO;
import capaDAOCC.PedidoReenvioDAO;

/**
 * Dice si este reenvio le va a exigir al asesor que explique por que.
 *
 * Ruta: /ProyectoPizzaAmericana/ReenvioExigeExplicacion   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Solo consulta, no modifica nada.  Acceso: No exige sesion.
 * Recibe (query/form): idpedido (integer), idformapago (integer), enviartienda (string).
 * Devuelve: application/json;charset=UTF-8; un arreglo con un objeto: requiere (boolean),
 * mensaje (string), idpedido (integer).
 * Lee: pedido, homologacion_forma_pago.
 * Escribe: nada.
 * Sistemas externos: ninguno.
 *
 * POR QUE EXISTE
 *
 * El bloqueo de verdad esta en PedidoCtrl.FinalizarPedidoReenvio, que rechaza el
 * reenvio si llega sin explicacion. Pero si la pantalla se enterara solo por ese
 * rechazo, tendria que volver a entrar a reenviar y el asesor veria DOS veces la
 * confirmacion del pedido, como si la primera no hubiera servido. Con esta consulta
 * la pantalla pregunta primero y manda el reenvio una sola vez, ya con la respuesta.
 *
 * Es deliberadamente barato: una consulta a `pedido` y una a la homologacion. Se
 * llama 6 veces al dia (519 reenvios en tres meses, medido el 2026-11-29).
 *
 * Trampas y riesgos conocidos:
 * - La forma de pago que importa es la que el asesor esta APLICANDO en el reenvio
 *   (idformapago homologado a la tienda), no la que tiene guardada el pedido.
 * - Si algo falla, responde requiere = false: esta consulta no puede ser la que
 *   impida reenviar un pedido, porque el central igual va a decidir de nuevo.
 *
 * Estado de esta descripcion: escrita junto con el servlet el 2026-11-29.
 */
@WebServlet("/ReenvioExigeExplicacion")
public class ReenvioExigeExplicacion extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public ReenvioExigeExplicacion() {
		super();
	}

	@SuppressWarnings("unchecked")
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json;charset=UTF-8");
		request.setCharacterEncoding("UTF-8");

		int idpedido = 0;
		int idformapago = 0;
		boolean enviarTienda = false;
		try {
			idpedido = Integer.parseInt(request.getParameter("idpedido"));
		} catch (Exception e) {
			idpedido = 0;
		}
		try {
			idformapago = Integer.parseInt(request.getParameter("idformapago"));
		} catch (Exception e) {
			idformapago = 0;
		}
		//OJO: Boolean.parseBoolean(null) devuelve false y no lanza excepcion, asi
		//que una pantalla que no mande el parametro nunca va a ver la pregunta.
		enviarTienda = Boolean.parseBoolean(request.getParameter("enviartienda"));

		boolean requiere = false;
		double valorPedido = 0.0;
		try {
			if (idpedido > 0) {
				PedidoReenvioDAO.Estado estado = PedidoReenvioDAO.obtenerEstado(idpedido);
				valorPedido = estado.valor;
				int idFormaPagoTienda = PedidoDAO.obtenerFormaPagoHomologadaTienda(estado.idTienda, idformapago);
				requiere = PedidoReenvioDAO.exigeExplicacion(estado, enviarTienda, idFormaPagoTienda);
			}
		} catch (Exception e) {
			//Ante la duda no se le pregunta nada al asesor: el central vuelve a
			//decidir cuando llegue el reenvio y ese si puede detenerlo.
			org.apache.log4j.Logger.getLogger("log_file")
					.error("ReenvioExigeExplicacion pedido " + idpedido + ": " + e.toString());
			requiere = false;
		}

		JSONArray lista = new JSONArray();
		JSONObject o = new JSONObject();
		o.put("requiere", requiere);
		o.put("mensaje", PedidoReenvioDAO.MENSAJE_EXPLICACION);
		o.put("idpedido", idpedido);
		o.put("valor", valorPedido);
		lista.add(o);

		PrintWriter out = response.getWriter();
		out.write(lista.toJSONString());
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
