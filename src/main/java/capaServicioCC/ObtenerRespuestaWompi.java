package capaServicioCC;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.Enumeration;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import capaControladorCC.PedidoCtrl;
import capaControladorCC.TiendaCtrl;
/**
 * Servicio que modifica datos de Pagos virtuales y conciliacion: invoca
 * PedidoCtrl.capturarEventoPagoWompi.
 *
 * Ruta: /ProyectoPizzaAmericana/ObtenerRespuestaWompi   Metodos: GET, POST (doPost delega en doGet).
 * Tipo: Modifica datos.  Acceso: Sin validacion propia.
 * Recibe: cuerpo de la peticion.
 * Devuelve: application/json; claves: mail.smtp.host, mail.smtp.ssl.protocols, respuesta.
 * Lee: cliente, estado_pedido, forma_pago, parametros, parametros_correo, pedido,
 * pedido_forma_pago, pedido_idlink, tienda.
 * Escribe: log_evento_wompi (INSERT), pedido (UPDATE), pedido_pago_virtual_consolidado
 * (INSERT/UPDATE).
 * Sistemas externos: Correo SMTP, Gmail, Wompi.
 *
 * Documentacion detallada: "Catalogo de servicios del central" (carpeta INVENTARIO SERVICIOS), ficha ObtenerRespuestaWompi.
 * Estado de esta descripcion: verificada a mano el 2026-10-23 leyendo servlet, controlador y DAO.
 */
@WebServlet("/ObtenerRespuestaWompi")
public class ObtenerRespuestaWompi extends HttpServlet {
	private static final long serialVersionUID = 1L;
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public ObtenerRespuestaWompi() {
        super();
        // TODO Auto-generated constructor stub
    }

	/**
	 * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
	 * Este servicio no recibe parámetros dado que no filtra la información, simplemente retorna en formato JSON 
	 * las tiendas o puntos de venta parametrizados en el sistema, invocando el método obtenerTiendas de la capa Tienda Controlador.
	 */
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		// TODO Auto-generated method stub
		try{
			response.addHeader("Access-Control-Allow-Origin", "*");
			//Devolveremos según documentación de WOMPI un JSON vacío
			response.setContentType("application/json");
			//Recuperamos el valor enviado en el body, el cual no tiene ninguna maración
			BufferedReader br = new BufferedReader(new InputStreamReader(request.getInputStream(), "UTF-8"));
			String line = null;
			StringBuilder sb = new StringBuilder();
			while ((line = br.readLine()) != null) {
				sb.append(line);
			}
			String dataJSON = sb.toString();
			//Verificacion de la firma de Wompi. Por defecto SOLO REGISTRA (WOMPIFIRMAEVENTOMODO != 'ENFORCE'):
			//no cambia lo que hace el servicio hasta que el log muestre que los eventos reales llegan firmados.
			if (!firmaAceptada(request, dataJSON)) {
				response.setStatus(403);
				return;
			}
			PedidoCtrl pedidoCtrl = new PedidoCtrl();
			String respuesta = pedidoCtrl.capturarEventoPagoWompi(dataJSON);
			//String respuesta = TienCtrl.obtenerTiendas();
			PrintWriter out = response.getWriter();
			//out.write(respuesta);
			response.setStatus(200);
			out.write(respuesta);
		}catch(Exception e){
			System.out.println(e.getMessage());
		}
	
	}

	/**
	 * Verifica la firma del evento y decide si se procesa.
	 *
	 * Parametros en general.parametros (valortexto):
	 *   WOMPISECRETOEVENTOS      secreto de eventos de PRODUCCION (tablero de Wompi, "Secretos para integracion tecnica")
	 *   WOMPISECRETOEVENTOSTEST  secreto de eventos de pruebas (sandbox)
	 *   WOMPIFIRMAEVENTOMODO     'ENFORCE' para rechazar lo que no venga firmado; otro valor = solo registrar
	 *
	 * Solo rechaza si el modo es ENFORCE Y hay secreto Y la firma falta o no coincide. Sin secreto, o ante
	 * cualquier error propio, deja pasar: esta verificacion nunca puede dejar de registrar un pago real.
	 * El log (WOMPIFIRMA|...) no lleva el secreto ni el checksum.
	 */
	private boolean firmaAceptada(HttpServletRequest request, String cuerpo) {
		try {
			boolean pruebas = utilidadesCC.FirmaEventoWompi.esPruebas(cuerpo);
			String secreto = capaDAOCC.ParametrosDAO
					.retornarValorAlfanumerico(pruebas ? "WOMPISECRETOEVENTOSTEST" : "WOMPISECRETOEVENTOS");
			String modo = capaDAOCC.ParametrosDAO.retornarValorAlfanumerico("WOMPIFIRMAEVENTOMODO");
			boolean enforce = modo != null && modo.trim().equalsIgnoreCase("ENFORCE");
			String veredicto = utilidadesCC.FirmaEventoWompi.verificar(cuerpo, secreto);
			String ip = request.getHeader("X-Forwarded-For");
			if (ip != null && ip.trim().length() > 0) {
				ip = ip.substring(ip.lastIndexOf(',') + 1).trim();
			} else {
				ip = request.getRemoteAddr();
			}
			boolean rechaza = enforce && (veredicto.equals(utilidadesCC.FirmaEventoWompi.FIRMA_INVALIDA)
					|| veredicto.equals(utilidadesCC.FirmaEventoWompi.SIN_FIRMA));
			System.out.println("WOMPIFIRMA|" + new java.sql.Timestamp(System.currentTimeMillis()) + "|" + veredicto
					+ "|" + (pruebas ? "test" : "prod") + "|modo=" + (enforce ? "ENFORCE" : "LOG") + "|"
					+ (rechaza ? "RECHAZADO" : "procesado") + "|ip=" + ip + "|largo=" + (cuerpo == null ? 0 : cuerpo.length()));
			return !rechaza;
		} catch (Throwable t) {
			return true;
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
