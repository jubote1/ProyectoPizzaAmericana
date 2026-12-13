package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;

import capaControladorCC.PedidoCtrl;
import capaControladorCC.TercerizadoDomicilioCtrl;

/**
 * Servicio que modifica datos de Plataformas (Rappi, DiDi, Kuno): invoca
 * TercerizadoDomicilioCtrl.crearOrdenRappiCargo.
 *
 * Ruta: /ProyectoPizzaAmericana/CrearOrdenRappiCargo   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Modifica datos.  Acceso: Sin validacion propia.
 * Recibe (query/form): idpedido (integer), idtienda (integer), numposheader (integer), latitud
 * (number), longitud (number), direccion (string), propina (integer, opcional: la paga la empresa),
 * nivel y eta (lo que mostro el semaforo, solo para anotarlo).
 * Devuelve: application/json;charset=UTF-8; claves: action_type, address, cargo_order_id, city,
 * comments, complement, description, dsnodbc, email, exito, external_picking_point_id, first_name,
 * ....
 * Lee: cliente, detalle_pedido, especialidad, excepcion_precio, municipio, parametros, pedido,
 * pedido_forma_pago, sabor_x_tipo_liquido, tienda.
 * Escribe: cliente (UPDATE), pedido (UPDATE), tercerizado_domicilio_evento (INSERT).
 * Sistemas externos: ArcGIS, Google Maps, Rappi.
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha CrearOrdenRappiCargo.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/CrearOrdenRappiCargo")
public class CrearOrdenRappiCargo extends HttpServlet {
	private static final long serialVersionUID = 1L;

	public CrearOrdenRappiCargo() {
		super();
	}

	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setCharacterEncoding("UTF-8");
		response.setContentType("application/json;charset=UTF-8");

		Logger logger = Logger.getLogger("log_file");
		int idpedido = 0;
		int idtienda = 0;
		int numposheader = 0;

		try {
		    if (request.getParameter("idpedido") != null) {
		        idpedido = Integer.parseInt(request.getParameter("idpedido"));
		    }
		} catch (Exception e) {
		    idpedido = 0;
		}

		try {
		    if (request.getParameter("idtienda") != null) {
		    	idtienda = Integer.parseInt(request.getParameter("idtienda"));
		    }
		} catch (Exception e) {
			idtienda = 0;
		}
		
		try {
		    if (request.getParameter("numposheader") != null) {
		    	numposheader = Integer.parseInt(request.getParameter("numposheader"));
		    }
		} catch (Exception e) {
			numposheader = 0;
		}

		double latitud = 0.0;
		double longitud = 0.0;

		try {
		    if (request.getParameter("latitud") != null && !request.getParameter("latitud").trim().isEmpty()) {
		        latitud = Double.parseDouble(request.getParameter("latitud"));
		    }
		} catch (Exception e) {
		    latitud = 0.0;
		}

		try {
		    if (request.getParameter("longitud") != null && !request.getParameter("longitud").trim().isEmpty()) {
		        longitud = Double.parseDouble(request.getParameter("longitud"));
		    }
		} catch (Exception e) {
		    longitud = 0.0;
		}

		String direccion = request.getParameter("direccion");
		if (direccion != null) {
			direccion = direccion.trim();
			if (direccion.isEmpty()) {
				direccion = null;
			}
		}

		//Semaforo y propina (ver SemaforoRappiCargoCtrl). Sin parametros se crea como siempre.
		int propina = 0;
		int eta = 0;
		try {
		    if (request.getParameter("propina") != null && !request.getParameter("propina").trim().isEmpty()) {
		        propina = Integer.parseInt(request.getParameter("propina").trim());
		    }
		} catch (Exception e) {
		    propina = -1; //ilegible: que se rechace en vez de mandar la orden sin la propina pedida
		}
		try {
		    eta = Integer.parseInt(request.getParameter("eta"));
		} catch (Exception e) {
		    eta = 0;
		}
		String nivel = request.getParameter("nivel") == null ? "" : request.getParameter("nivel");
		HttpSession sesion = request.getSession(false);
		String usuario = sesion == null || sesion.getAttribute("usuario") == null
		        ? "" : String.valueOf(sesion.getAttribute("usuario"));

		TercerizadoDomicilioCtrl terceridadoCtrl =
		        new TercerizadoDomicilioCtrl();

		String respuesta = terceridadoCtrl.crearOrdenRappiCargo(
		        idpedido,
		        idtienda,
		        numposheader,
		        latitud,
		        longitud,
		        direccion,
		        propina,
		        usuario,
		        nivel,
		        eta
		);

		PrintWriter out = response.getWriter();
		out.write(respuesta);
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}
}
