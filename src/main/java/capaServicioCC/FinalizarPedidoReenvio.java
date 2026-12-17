package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import capaControladorCC.PedidoCtrl;
import capaModeloCC.Usuario;

/**
 * Vuelve a armar el JSON de un pedido ya finalizado para reenviarlo a la tienda.
 *
 * Ruta: /ProyectoPizzaAmericana/FinalizarPedidoReenvio   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Modifica datos.  Acceso: Lee la sesion pero no la exige.
 * Recibe (query/form): idpedido (integer), idformapago (integer), valorformapago (number),
 * valortotal (number), idcliente (integer), insertado (integer), tiempopedido (number),
 * enviartienda (string).
 * Devuelve: application/json;charset=UTF-8; claves: apellidos, apiKey, bloqueado, cantidad,
 * cantidaditempedido, clientId, cliente, clientesiniden, contactEvent, contactExtEventType, date,
 * descuento, ....
 * Lee: adicion_detalle_pedido, cliente, detalle_pedido, especialidad, excepcion_precio,
 * homologacion_forma_pago, homologacion_producto, integracion_crm, marcacion, marcacion_pedido.
 * Escribe: pedido (UPDATE).
 * Sistemas externos: Correo SMTP, Gmail, Rappi, SALESmanago, Wompi.
 *
 * Trampas y riesgos conocidos:
 * - Con enviartienda = false se puede finalizar sin enviar: asi nacen pedidos "finalizados" que
 *   la tienda no tiene.
 * - Igual que FinalizarPedido, el usuariopedido hacia la tienda es CONTACT.
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha FinalizarPedidoReenvio.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/FinalizarPedidoReenvio")
public class FinalizarPedidoReenvio extends HttpServlet {
	private static final long serialVersionUID = 1L;
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public FinalizarPedidoReenvio() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 * El servicio recibe como par�metro el idpedido, el idformapgo, el idcliente asociado al pedido, un marcador que nos
	 * indica si el cliente fue insertado o por el contrario actualizado, valor de la forma pago del cliente, con los datos
	 * anteriores se invocar� el m�todo de la capa controlador pedido FinalizarPedido.
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json;charset=UTF-8");
		HttpSession sesion = request.getSession();
		request.setCharacterEncoding("UTF-8");
		int idpedido = Integer.parseInt(request.getParameter("idpedido"));
		int idformapago;
		int idcliente;
		int insertado;
		double valorformapago;
		double valortotal;
		double tiempoPedido;
		boolean enviarTienda;
		//Capturamos la informaci�n de la sesion del usuario que est� ejecutando la inserci�n
		Usuario usuario = (Usuario) sesion.getAttribute("usuario");
		String userReenvio = "" ;
		//Al no existir el usuario logueado es posible que produza una excepcion
		try
		{
			userReenvio = usuario.getNombreUsuario();
			
			
		}catch(Exception e)
		{	
		}
		
		try
		{
			idformapago = Integer.parseInt(request.getParameter("idformapago"));
		}catch(Exception e)
		{
			idformapago = 0;
		}
		try{
			valorformapago = Double.parseDouble(request.getParameter("valorformapago"));
		}catch(Exception e)
		{
			valorformapago = 0;
		}
		try{
			valortotal = Double.parseDouble(request.getParameter("valortotal"));
		}catch(Exception e)
		{
			valortotal = 0;
		}
		try{
			idcliente = Integer.parseInt(request.getParameter("idcliente"));
		}catch(Exception e)
		{
			idcliente = 0;
		}
		try{
			insertado = Integer.parseInt(request.getParameter("insertado"));
		}catch(Exception e)
		{
			insertado = 0;
		}
		try{
			tiempoPedido = Double.parseDouble(request.getParameter("tiempopedido"));
		}catch(Exception e)
		{
			tiempoPedido = 0;
		}
		//OJO: Boolean.parseBoolean(null) devuelve false, NO lanza excepcion, asi que
		//el catch de abajo nunca corre y una pantalla que no mande el parametro deja
		//enviarTienda en false aunque despues SI mande el pedido a la tienda desde el
		//navegador. Por eso las tres pantallas que reenvian tienen que mandarlo.
		try
		{
			enviarTienda = Boolean.parseBoolean((request.getParameter("enviartienda")));
		}catch(Exception e)
		{
			enviarTienda = true;
		}
		//Por que el asesor esta reenviando. Solo se exige cuando el pedido va a la
		//tienda con pago virtual y sin pago; ver PedidoReenvioDAO.exigeExplicacion.
		String explicacion = request.getParameter("explicacion");
		if (explicacion == null)
		{
			explicacion = "";
		}
		int idPedidoOrigen = 0;
		try {
			String pOrig = request.getParameter("idpedidoorigen");
			if (pOrig != null && !pOrig.trim().isEmpty()) {
				idPedidoOrigen = Integer.parseInt(pOrig.trim());
			}
		} catch (Exception e) {
			idPedidoOrigen = 0;
		}
		String motivoReemplazo = request.getParameter("motivoreemplazo");
		if (motivoReemplazo == null) {
			motivoReemplazo = "";
		}
		PedidoCtrl PedidoCtrl = new PedidoCtrl();
        String respuesta = PedidoCtrl.FinalizarPedidoReenvio(idpedido, idformapago, valorformapago, valortotal, idcliente, insertado, tiempoPedido, userReenvio, enviarTienda, explicacion, idPedidoOrigen, motivoReemplazo);
        System.out.println(respuesta);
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
