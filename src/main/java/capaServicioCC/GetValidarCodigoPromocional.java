package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.CodigoPromoCtrl;
import capaControladorCC.PromocionesCtrl;
import capaDAOCC.AcumulacionPromoDAO;

/**
 * Dice si un codigo promocional existe, esta vigente y se puede usar.
 *
 * Ruta: /ProyectoPizzaAmericana/GetValidarCodigoPromocional   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Consulta.  Acceso: Sin validacion propia.
 * Recibe (query/form): codigopromocional (string); opcionales canal, productos (ids del POS separados
 * por coma, tomador nuevo), idpedido (pedido del central, tomador anterior) y accion=acumulacion
 * (revision final: solo mira si el codigo se puede combinar con lo que lleva el pedido).
 * Si el codigo sirve pero no se puede combinar con las promociones del pedido responde NOAPLICA.
 * Devuelve: application/json; claves: codigopromocional, fechacaducidad, idcliente, idoferta,
 * idofertacliente, ingresooferta, mensaje, observacion, pqrs, redparcial, respuesta, saldo, ....
 * Lee: oferta, oferta_cliente.
 *
 * Trampas y riesgos conocidos:
 * - El freno por intentos es por IP y vive en la memoria del servidor: se pierde al reiniciar y,
 *   detras de un proxy, todas las personas comparten IP.
 * - No valida que el codigo corresponda al cliente que esta en la llamada: un codigo personal de
 *   otro cliente es valido para quien lo conozca.
 * - El codigo se compara con consultas preparadas (no inyectable).
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha GetValidarCodigoPromocional.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/GetValidarCodigoPromocional")
public class GetValidarCodigoPromocional extends HttpServlet {
	private static final long serialVersionUID = 1L;
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public GetValidarCodigoPromocional() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 * El servicio recibe como parámetro del teléfono el cual es manejado como un String, con base en esto se retorna
	 * en formato JSON todos los registros que tiene asociado el cliente en la tabla de clientes con el teléfono indicado.
	 * Lo anterior invocando el método obtenerCliente(tel) de la capa controlador cliente.
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		response.addHeader("Access-Control-Allow-Origin", "*");
		try{
			String codigoPromocional = request.getParameter("codigopromocional");
			response.addHeader("Access-Control-Allow-Origin", "*");
			response.setContentType("application/json");
			//Este servicio no pide sesion, asi que se frena a quien prueba codigos al azar.
			final String origen = request.getRemoteAddr() + "|legado";
			if(utilidadesCC.LimitadorIntentos.bloqueado(origen))
			{
				//Se dice el motivo Y cuanto falta: antes la pantalla mostraba
				//"CODIGO PROMOCIONAL NO EXISTE" y quien probaba codigos no entendia
				//que se habia frenado el solo.
				final int faltan = utilidadesCC.LimitadorIntentos.minutosRestantes(origen);
				final String espera = faltan > 0 ? (" Intente de nuevo en " + faltan + " minuto(s).") : "";
				response.getWriter().write("{\"respuesta\":\"NOK\",\"motivo\":\"Demasiados codigos fallidos desde este equipo."
						+ espera + "\",\"mensaje\":\"Demasiados intentos.\"}");
				return;
			}
			//El canal dice de donde viene el pedido, para el filtro de canales de la
			//oferta: V tienda virtual, C contact center, M mostrador, P plataforma.
			//Si NO llega, el filtro no rechaza a nadie: hay llamadores viejos que no lo
			//mandan, y no se le puede negar el descuento a un cliente por un dato que
			//nunca se le pidio a quien llama.
			PromocionesCtrl promoCtrl = new PromocionesCtrl();
			String canalRecibido = request.getParameter("canal");
			final String limpio = codigoPromocional == null ? "" : codigoPromocional.trim();
			final AcumulacionPromoDAO.Pedido pedido = AcumulacionPromoDAO.pedido(request.getParameter("productos"),
					null, request.getParameter("idpedido"));
			String respuesta;
			if("acumulacion".equals(request.getParameter("accion")))
			{
				respuesta = CodigoPromoCtrl.revisarAcumulacion(limpio, pedido);
			}else
			{
				respuesta = promoCtrl.retornarOfertaCodigoPromocional(codigoPromocional,
						canalRecibido == null ? "" : canalRecibido.trim());
				if(respuesta.contains("\"respuesta\":\"OK\""))
				{
					respuesta = completarRespuesta(respuesta, limpio, pedido);
				}
			}
			if(respuesta.contains("\"respuesta\":\"NOK\""))
			{
				utilidadesCC.LimitadorIntentos.registrarFallo(origen);
			}
			PrintWriter out = response.getWriter();
			out.write(respuesta);
			
		}catch(Exception e){
			System.out.println(e.getMessage());
		}
	}

	/**
	 * A un codigo que ya paso las validaciones le revisa la combinacion con promociones y le agrega
	 * el tope y el monto minimo de la oferta, para que la pantalla calcule lo mismo que el servidor.
	 * Si no se puede combinar, la respuesta pasa a NOAPLICA: no es NOK a proposito, porque el codigo
	 * si existe y no debe contar como intento fallido.
	 */
	@SuppressWarnings("unchecked")
	private static String completarRespuesta(final String respuesta, final String codigo,
			final AcumulacionPromoDAO.Pedido pedido) {
		try (java.sql.Connection cn = new conexionCC.ConexionBaseDatos().obtenerConexionBDPrincipal()) {
			final capaDAOCC.CodigoPromoDAO.Codigo c = capaDAOCC.CodigoPromoDAO.buscar(cn, codigo);
			if(c == null)
			{
				return respuesta;
			}
			final String motivo = AcumulacionPromoDAO.rechazo(cn, c.idOferta, pedido);
			final org.json.simple.JSONObject j;
			if(motivo != null)
			{
				j = new org.json.simple.JSONObject();
				j.put("respuesta", "NOAPLICA");
				j.put("motivo", motivo);
			}else
			{
				j = (org.json.simple.JSONObject) new org.json.simple.parser.JSONParser().parse(respuesta);
				j.put("topedescuento", Double.valueOf(c.tope));
				j.put("montominimo", Double.valueOf(c.montoMinimo));
			}
			return j.toJSONString();
		} catch (final Exception e) {
			org.apache.log4j.Logger.getLogger("log_file").error("GetValidarCodigoPromocional.completarRespuesta: " + e);
			return respuesta;
		}
	}

	/**
	 * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
	 */
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		doGet(request, response);
	}

}
