package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaControladorCC.AutogestionCtrl;
import capaControladorCC.CentralTelefonicaCtrl;
import capaDAOCC.AutogestionDAO;
import capaModeloCC.CorreoElectronico;
import utilidadesCC.ControladorEnvioCorreo;
import utilidadesCC.CorreoConAdjunto;

/**
 * Autogestion de pedidos PARA EL POS DE LA TIENDA.
 *
 * Ruta: /ProyectoPizzaAmericana/AutogestionPedidoPos   Metodos: GET.
 * Tipo: Consulta (deja auditoria en autogestion_consulta).
 * Acceso: sin sesion de navegador -el POS no la tiene-. Ver "Quien puede" mas abajo.
 *
 * Es el gemelo de {@link AutogestionPedidos}, que es el de la pantalla web. Arman la
 * respuesta con el MISMO controlador, {@link AutogestionCtrl}, a proposito: lo que ve el
 * administrador en la tienda tiene que ser exactamente lo que ve el lider de zona en el
 * central, o dejan de estar hablando del mismo pedido. Lo unico que cambia es como entra
 * cada uno y, en las grabaciones, por donde sale el audio.
 *
 * Parametro accion:
 *   pedido       idtienda, numero, idempleado
 *   plataforma   idtienda, numero, idempleado (pregunta a DiDi o Rappi en ese momento)
 *   llamadas     idtienda, numero, idempleado DE UN ADMINISTRADOR
 *   audiocorreo  idtienda, numero, idempleado DE UN ADMINISTRADOR, telefono, id
 *
 * QUIEN PUEDE
 *   Consultar el pedido: cualquier usuario del POS. Son los datos del pedido que esa
 *   tienda ya tiene en su propia base; lo que agrega la pantalla es el lado del central.
 *   Las llamadas y las grabaciones: solo un administrador ACTIVO de general.empleado, que
 *   en la tienda se identifica con su huella antes de pedirlas.
 *
 * LA GRABACION NO BAJA AL POS. Se le manda por correo al administrador que autorizo, a la
 * direccion que tiene en su ficha de empleado. Quien llama al servicio no escoge el
 * destinatario: solo dice quien autorizo, y el correo lo resuelve el central. Asi el audio
 * no queda suelto en el computador de la tienda y queda claro en la auditoria a nombre de
 * quien se pidio.
 *
 * El telefono nunca llega "a lo que diga el POS": se compara contra los telefonos del
 * pedido consultado, igual que en la pantalla web, para que nadie pueda usar el servicio
 * para escuchar las llamadas de un numero cualquiera.
 */
@WebServlet("/AutogestionPedidoPos")
@SuppressWarnings("unchecked")
public class AutogestionPedidoPos extends HttpServlet {

	private static final long serialVersionUID = 1L;

	/** Gmail rechaza por encima de 25 MB; se corta antes para avisar bien y no fallar feo. */
	private static final int TOPE_ADJUNTO = 20 * 1024 * 1024;

	private static final String CUENTA = "CUENTACORREOREPORTES";
	private static final String CLAVE = "CLAVECORREOREPORTE";

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setHeader("Cache-Control", "no-store");
		try {
			final String accion = texto(request.getParameter("accion"));
			final int idTienda = entero(request.getParameter("idtienda"));
			final int numero = entero(request.getParameter("numero"));
			final int idEmpleado = entero(request.getParameter("idempleado"));
			if (idTienda <= 0 || numero <= 0) {
				error(response, HttpServletResponse.SC_BAD_REQUEST, "Indique la tienda y el número del pedido.");
				return;
			}
			final Map<String, String> tienda = AutogestionDAO.tienda(idTienda);
			if (tienda == null) {
				error(response, HttpServletResponse.SC_BAD_REQUEST, "Esa tienda no existe.");
				return;
			}
			final String nombreTienda = tienda.get("nombre");
			final String hosbd = tienda.get("hosbd");

			if ("pedido".equals(accion)) {
				AutogestionDAO.registrarConsulta(idEmpleado, quien(request), "PEDIDO-POS", idTienda, numero, "");
				json(response, AutogestionCtrl.consultarPedido(idTienda, nombreTienda, hosbd, numero));
				return;
			}
			if ("plataforma".equals(accion)) {
				final ArrayList<Map<String, String>> pedidos = AutogestionDAO.pedidosDeHoy(idTienda, numero);
				if (pedidos.isEmpty()) {
					error(response, HttpServletResponse.SC_NOT_FOUND, "No encontramos ese pedido en el sistema.");
					return;
				}
				json(response, AutogestionCtrl.consultarPlataforma(idTienda, pedidos.get(0)));
				return;
			}

			// De aqui para abajo todo es grabaciones: exige administrador.
			final Map<String, String> admin = AutogestionDAO.administrador(idEmpleado);
			if (admin == null) {
				error(response, HttpServletResponse.SC_FORBIDDEN,
						"Para las llamadas se necesita un administrador activo. Quién autorizó no lo es, "
								+ "o es un usuario creado solo en la tienda.");
				return;
			}
			final List<String> telefonos = telefonos(idTienda, numero, hosbd);
			if ("llamadas".equals(accion)) {
				AutogestionDAO.registrarConsulta(idEmpleado, quien(request), "LLAMAD-POS", idTienda, numero,
						nombreCorto(admin));
				json(response, llamadas(telefonos));
				return;
			}
			if ("audiocorreo".equals(accion)) {
				audioPorCorreo(request, response, admin, idTienda, numero, nombreTienda, telefonos);
				return;
			}
			error(response, HttpServletResponse.SC_BAD_REQUEST, "Acción desconocida.");
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionPedidoPos: " + e.toString(), e);
			error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					"No se pudo hacer la consulta. Intente de nuevo.");
		}
	}

	// -------------------------------------------------------------------------------------
	// Grabaciones
	// -------------------------------------------------------------------------------------

	private JSONObject llamadas(final List<String> telefonos) {
		final JSONObject r = new JSONObject();
		final JSONArray lista = new JSONArray();
		r.put("llamadas", lista);
		if (!CentralTelefonicaCtrl.configurada()) {
			r.put("aviso", "La conexión con la central telefónica todavía no está configurada.");
			return r;
		}
		if (telefonos.isEmpty()) {
			r.put("aviso", "El pedido no tiene un teléfono con el cual buscar.");
			return r;
		}
		try {
			for (final String telefono : telefonos) {
				for (final Object x : (JSONArray) CentralTelefonicaCtrl.llamadas(telefono, hoy()).get("llamadas")) {
					final JSONObject llamada = (JSONObject) x;
					llamada.put("telefono", telefono);
					lista.add(llamada);
				}
			}
			if (lista.isEmpty()) {
				r.put("aviso", "La central no registra llamadas de hoy con " + String.join(" ni ", telefonos) + ".");
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionPedidoPos llamadas: " + e.toString());
			r.put("aviso", "La central telefónica no respondió. Intente de nuevo en un momento.");
		}
		return r;
	}

	/**
	 * Trae la grabacion de la central y se la manda por correo al administrador que
	 * autorizo. El POS nunca recibe el audio.
	 */
	private void audioPorCorreo(final HttpServletRequest request, final HttpServletResponse response,
			final Map<String, String> admin, final int idTienda, final int numero, final String nombreTienda,
			final List<String> telefonos) throws Exception {
		final String id = texto(request.getParameter("id"));
		final String telefono = texto(request.getParameter("telefono"));
		if (!CentralTelefonicaCtrl.configurada()) {
			error(response, HttpServletResponse.SC_CONFLICT,
					"La conexión con la central telefónica todavía no está configurada.");
			return;
		}
		if (!telefonos.contains(telefono) || !id.matches("[A-Za-z0-9._\\-]{1,160}") || id.contains("..")) {
			error(response, HttpServletResponse.SC_FORBIDDEN, "Esa grabación no corresponde a este pedido.");
			return;
		}
		final String correo = texto(admin.get("email"));
		if (!ControladorEnvioCorreo.esDireccionValida(correo)) {
			error(response, HttpServletResponse.SC_CONFLICT, nombreCorto(admin)
					+ " no tiene un correo válido en su ficha de empleado, así que no hay a dónde "
					+ "mandarle la grabación. Pídale a Tecnología que se lo registre.");
			return;
		}
		// La central vuelve a comprobar que la grabacion sea de ese telefono y de hoy.
		final byte[] wav = CentralTelefonicaCtrl.audio(telefono, hoy(), id);
		if (wav == null || wav.length == 0) {
			error(response, HttpServletResponse.SC_NOT_FOUND, "La central no entregó esa grabación.");
			return;
		}
		if (wav.length > TOPE_ADJUNTO) {
			error(response, HttpServletResponse.SC_CONFLICT, "Esa grabación pesa "
					+ (wav.length / (1024 * 1024)) + " MB y no cabe en un correo. Pídala por la pantalla de "
					+ "Autogestión del sistema central.");
			return;
		}
		final CorreoElectronico cuenta = ControladorEnvioCorreo.recuperarCorreo(CUENTA, CLAVE);
		final String archivo = "llamada_" + nombreTienda.replaceAll("[^A-Za-z0-9]", "") + "_" + numero + "_"
				+ telefono + ".wav";
		final boolean enviado = CorreoConAdjunto.enviar(cuenta, correo,
				"Grabación de llamada - pedido " + numero + " de " + nombreTienda, cuerpo(admin, nombreTienda,
						numero, telefono, wav.length), wav, archivo, "audio/wav");
		AutogestionDAO.registrarConsulta(entero(admin.get("id")), quien(request), "AUDIO-POS", idTienda, numero,
				(enviado ? "enviado a " : "FALLO el envio a ") + correo + " [" + id + "]");
		if (!enviado) {
			error(response, HttpServletResponse.SC_BAD_GATEWAY,
					"No se pudo enviar el correo con la grabación. Intente de nuevo en un momento.");
			return;
		}
		final JSONObject r = new JSONObject();
		r.put("enviado", Boolean.TRUE);
		r.put("correo", correo);
		r.put("administrador", nombreCorto(admin));
		r.put("megas", String.format("%.1f", Double.valueOf(wav.length / (1024.0 * 1024.0))));
		json(response, r);
	}

	private static String cuerpo(final Map<String, String> admin, final String nombreTienda, final int numero,
			final String telefono, final int bytes) {
		final StringBuilder h = new StringBuilder();
		h.append("<p>Hola ").append(escapar(nombreCorto(admin))).append(",</p>");
		h.append("<p>Esta es la grabación que usted solicitó desde la Autogestión de pedidos del punto ");
		h.append("de venta.</p><ul>");
		h.append("<li><b>Tienda:</b> ").append(escapar(nombreTienda)).append("</li>");
		h.append("<li><b>Pedido:</b> ").append(numero).append("</li>");
		h.append("<li><b>Teléfono:</b> ").append(escapar(telefono)).append("</li>");
		h.append("<li><b>Solicitada:</b> ")
				.append(new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date())).append("</li>");
		h.append("<li><b>Tamaño:</b> ").append(String.format("%.1f", Double.valueOf(bytes / (1024.0 * 1024.0))))
				.append(" MB</li>");
		h.append("</ul>");
		h.append("<p>Es la llamada de un cliente. Mantenga el archivo dentro de la empresa: no lo reenvíe a ");
		h.append("terceros ni lo publique.</p>");
		h.append("<p style=\"color:#777;font-size:12px\">Mensaje automático del sistema de Pizza Americana. ");
		h.append("No responda a esta dirección.</p>");
		return h.toString();
	}

	// -------------------------------------------------------------------------------------
	// Apoyo
	// -------------------------------------------------------------------------------------

	private List<String> telefonos(final int idTienda, final int numero, final String hosbd) {
		final ArrayList<Map<String, String>> pedidos = AutogestionDAO.pedidosDeHoy(idTienda, numero);
		return AutogestionCtrl.telefonosDelPedido(pedidos.isEmpty() ? null : pedidos.get(0),
				AutogestionDAO.leerTienda(hosbd, numero).pedido);
	}

	/** Quien aparece en la auditoria: el usuario del POS, recortado a lo que cabe. */
	private static String quien(final HttpServletRequest request) {
		final String u = texto(request.getParameter("usuario"));
		final String valor = u.length() == 0 ? "POS" : ("POS " + u);
		return valor.length() > 50 ? valor.substring(0, 50) : valor;
	}

	private static String nombreCorto(final Map<String, String> admin) {
		final String largo = texto(admin.get("nombre_largo"));
		return largo.length() > 0 ? largo : texto(admin.get("nombre"));
	}

	private static String escapar(final String v) {
		return v == null ? "" : v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private static String hoy() {
		return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
	}

	private static String texto(final String v) {
		return v == null ? "" : v.trim();
	}

	private static int entero(final String v) {
		try {
			return Integer.parseInt(texto(v));
		} catch (final Exception e) {
			return 0;
		}
	}

	private static void json(final HttpServletResponse response, final JSONObject cuerpo) throws IOException {
		response.setContentType("application/json;charset=UTF-8");
		final PrintWriter out = response.getWriter();
		out.print(cuerpo.toJSONString());
		out.flush();
	}

	private static void error(final HttpServletResponse response, final int codigo, final String mensaje)
			throws IOException {
		response.setStatus(codigo);
		final JSONObject o = new JSONObject();
		o.put("error", mensaje);
		json(response, o);
	}
}
