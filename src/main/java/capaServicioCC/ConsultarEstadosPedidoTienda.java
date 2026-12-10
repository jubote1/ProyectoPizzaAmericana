package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.EstadosPedidosTodasCtrl;
import capaControladorCC.PedidoCtrl;

/**
 * Servicio de consulta de Tiendas y operacion: invoca PedidoCtrl.consultarEstadosPedidoTienda
 * para una tienda puntual (idtienda > 0) o EstadosPedidosTodasCtrl.consultarTodas() cuando
 * idtienda = 0 (consolida todas las tiendas funcionales en paralelo).
 *
 * Ruta: /ProyectoPizzaAmericana/ConsultarEstadosPedidoTienda   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Consulta.  Acceso: Sin validacion propia.
 * Recibe (query/form): idtienda (integer; 0 = todas las tiendas funcionales).
 * Devuelve: application/json; para idtienda = 0 devuelve objeto {pedidos, tiendas_ok, tiendas_total, tiendas_error}.
 * Lee: tienda.
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha ConsultarEstadosPedidoTienda.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/ConsultarEstadosPedidoTienda")
public class ConsultarEstadosPedidoTienda extends HttpServlet {
	private static final long serialVersionUID = 1L;
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public ConsultarEstadosPedidoTienda() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 * El servicio recibe como parámetro el idtienda (0 para todas las tiendas funcionales en paralelo)
	 * y retorna el JSON con los pedidos de la(s) tienda(s).
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		int idTienda = 0;
		try
		{
			idTienda = Integer.parseInt(request.getParameter("idtienda"));
		}catch(Exception e)
		{
			idTienda = 0;
		}
		String respuesta;
		if (idTienda <= 0) {
			respuesta = EstadosPedidosTodasCtrl.consultarTodas();
		} else {
			PedidoCtrl PedidoCtrl = new PedidoCtrl();
			respuesta = PedidoCtrl.consultarEstadosPedidoTienda(idTienda);
		}
        PrintWriter out = response.getWriter();
		out.write(respuesta);
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		doGet(request, response);
	}
	

}
