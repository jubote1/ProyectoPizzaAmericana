package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import capaControladorCC.AutogestionCtrl;
import capaControladorCC.CentralTelefonicaCtrl;
import capaControladorCC.RestriccionTiendaCtrl;
import capaDAOCC.AutogestionDAO;
import capaModeloCC.Usuario;

/**
 * Autogestion de pedidos: que paso con un pedido de HOY cuando no hay quien conteste en
 * el contact center.
 *
 * Ruta: /ProyectoPizzaAmericana/AutogestionPedidos   Metodos: GET.
 * Tipo: Solo consulta (deja auditoria en autogestion_consulta).
 * Acceso: exige sesion Y que un rol del usuario tenga la pantalla Autogestion.html. Se
 *   valida aqui, no solo en el menu: la respuesta trae datos del cliente y grabaciones.
 * Parametro accion:
 *   contexto     fecha de hoy y las tiendas que puede consultar
 *   pedido       idtienda, numero
 *   plataforma   idtienda, numero (pregunta a DiDi o Rappi en ese momento)
 *   llamadas     idtienda, numero (llamadas de hoy del telefono DEL PEDIDO)
 *   audio        idtienda, numero, id (una de esas llamadas)
 *
 * El telefono nunca llega desde el navegador: sale del pedido consultado, asi nadie puede
 * usar la pantalla para escuchar las llamadas de un numero cualquiera.
 */
@WebServlet("/AutogestionPedidos")
@SuppressWarnings("unchecked")
public class AutogestionPedidos extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.setHeader("Cache-Control", "no-store");
		final HttpSession sesion = request.getSession(false);
		final Object guardado = sesion == null ? null : sesion.getAttribute("usuario");
		if (!(guardado instanceof Usuario) || ((Usuario) guardado).getId() <= 0) {
			error(response, HttpServletResponse.SC_UNAUTHORIZED, "Su sesi\u00f3n se venci\u00f3. Ingrese de nuevo.");
			return;
		}
		final Usuario usuario = (Usuario) guardado;
		if (!AutogestionDAO.tieneAcceso(usuario.getId())) {
			error(response, HttpServletResponse.SC_FORBIDDEN, "Su usuario no tiene acceso a Autogesti\u00f3n.");
			return;
		}
		try {
			final String accion = texto(request.getParameter("accion"));
			if ("contexto".equals(accion)) {
				json(response, contexto(request, usuario));
				return;
			}
			final int idTienda = entero(request.getParameter("idtienda"));
			final int numero = entero(request.getParameter("numero"));
			if (idTienda <= 0 || numero <= 0) {
				error(response, HttpServletResponse.SC_BAD_REQUEST, "Indique la tienda y el n\u00famero del pedido.");
				return;
			}
			Map<String, String> tienda = null;
			for (final Map<String, String> t : tiendasPermitidas(request, usuario)) {
				if (entero(t.get("idtienda")) == idTienda) {
					tienda = t;
				}
			}
			if (tienda == null) {
				error(response, HttpServletResponse.SC_FORBIDDEN, "Solo puede consultar pedidos de su tienda.");
				return;
			}
			if ("pedido".equals(accion)) {
				AutogestionDAO.registrarConsulta(usuario.getId(), usuario.getNombreUsuario(), "PEDIDO", idTienda,
						numero, "");
				json(response, AutogestionCtrl.consultarPedido(idTienda, tienda.get("nombre"), tienda.get("hosbd"),
						numero));
			} else if ("plataforma".equals(accion)) {
				final ArrayList<Map<String, String>> pedidos = AutogestionDAO.pedidosDeHoy(idTienda, numero);
				if (pedidos.isEmpty()) {
					error(response, HttpServletResponse.SC_NOT_FOUND, "No encontramos ese pedido en el sistema.");
					return;
				}
				json(response, AutogestionCtrl.consultarPlataforma(idTienda, pedidos.get(0)));
			} else if ("llamadas".equals(accion)) {
				AutogestionDAO.registrarConsulta(usuario.getId(), usuario.getNombreUsuario(), "LLAMADAS", idTienda,
						numero, "");
				json(response, llamadas(telefonos(idTienda, numero, tienda.get("hosbd"))));
			} else if ("audio".equals(accion)) {
				audio(request, response, usuario, idTienda, numero, telefonos(idTienda, numero, tienda.get("hosbd")));
			} else {
				error(response, HttpServletResponse.SC_BAD_REQUEST, "Acci\u00f3n desconocida.");
			}
		} catch (final Exception e) {
			Logger.getLogger("log_file").error("AutogestionPedidos: " + e.toString(), e);
			error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					"No se pudo hacer la consulta. Intente de nuevo.");
		}
	}

	/**
	 * Un administrador de tienda ve la suya (la regla de los reportes) y ademas aquella donde
	 * marco ingreso hoy, para que pueda usarla el dia que esta cubriendo otra.
	 */
	private ArrayList<Map<String, String>> tiendasPermitidas(final HttpServletRequest request,
			final Usuario usuario) {
		final ArrayList<Map<String, String>> todas = AutogestionDAO.tiendas();
		final RestriccionTiendaCtrl.Restriccion restriccion = RestriccionTiendaCtrl.de(request);
		if (!restriccion.restringido) {
			return todas;
		}
		final List<Integer> propias = AutogestionDAO.tiendasDondeMarcoHoy(usuario.getId());
		if (restriccion.idTienda > 0) {
			propias.add(Integer.valueOf(restriccion.idTienda));
		}
		final ArrayList<Map<String, String>> permitidas = new ArrayList<Map<String, String>>();
		for (final Map<String, String> t : todas) {
			if (propias.contains(Integer.valueOf(entero(t.get("idtienda"))))) {
				permitidas.add(t);
			}
		}
		return permitidas;
	}

	private JSONObject contexto(final HttpServletRequest request, final Usuario usuario) {
		final JSONObject r = new JSONObject();
		r.put("fecha", new SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", new Locale("es", "CO")).format(new Date()));
		final JSONArray tiendas = new JSONArray();
		for (final Map<String, String> t : tiendasPermitidas(request, usuario)) {
			final JSONObject o = new JSONObject();
			o.put("idtienda", Integer.valueOf(entero(t.get("idtienda"))));
			o.put("nombre", t.get("nombre"));
			tiendas.add(o);
		}
		r.put("tiendas", tiendas);
		final List<Integer> hoy = AutogestionDAO.tiendasDondeMarcoHoy(usuario.getId());
		r.put("tiendaSugerida", hoy.isEmpty() ? Integer.valueOf(RestriccionTiendaCtrl.de(request).idTienda)
				: hoy.get(0));
		r.put("telefoniaConfigurada", Boolean.valueOf(CentralTelefonicaCtrl.configurada()));
		return r;
	}

	private List<String> telefonos(final int idTienda, final int numero, final String hosbd) {
		final ArrayList<Map<String, String>> pedidos = AutogestionDAO.pedidosDeHoy(idTienda, numero);
		return AutogestionCtrl.telefonosDelPedido(pedidos.isEmpty() ? null : pedidos.get(0),
				AutogestionDAO.leerTienda(hosbd, numero).pedido);
	}

	private static String hoy() {
		return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
	}

	private JSONObject llamadas(final List<String> telefonos) {
		final JSONObject r = new JSONObject();
		final JSONArray lista = new JSONArray();
		r.put("llamadas", lista);
		if (!CentralTelefonicaCtrl.configurada()) {
			r.put("aviso", "La conexi\u00f3n con la central telef\u00f3nica todav\u00eda no est\u00e1 configurada.");
			return r;
		}
		if (telefonos.isEmpty()) {
			r.put("aviso", "El pedido no tiene un tel\u00e9fono con el cual buscar.");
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
			Logger.getLogger("log_file").error("Autogestion llamadas: " + e.toString());
			r.put("aviso", "La central telef\u00f3nica no respondi\u00f3. Intente de nuevo en un momento.");
		}
		return r;
	}

	private void audio(final HttpServletRequest request, final HttpServletResponse response, final Usuario usuario,
			final int idTienda, final int numero, final List<String> telefonos) throws Exception {
		final String id = texto(request.getParameter("id"));
		final String telefono = texto(request.getParameter("telefono"));
		if (!CentralTelefonicaCtrl.configurada() || !telefonos.contains(telefono)
				|| !id.matches("[A-Za-z0-9._\\-]{1,160}") || id.contains("..")) {
			error(response, HttpServletResponse.SC_FORBIDDEN, "Esa grabaci\u00f3n no corresponde a este pedido.");
			return;
		}
		// La central vuelve a comprobar que la grabacion sea de ese telefono y de hoy.
		final byte[] wav = CentralTelefonicaCtrl.audio(telefono, hoy(), id);
		AutogestionDAO.registrarConsulta(usuario.getId(), usuario.getNombreUsuario(), "AUDIO", idTienda, numero, id);
		response.setContentType("audio/wav");
		response.setContentLength(wav.length);
		response.getOutputStream().write(wav);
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
