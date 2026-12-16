package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.regex.Pattern;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.http.HttpResponse;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.util.EntityUtils;
import org.apache.log4j.Logger;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaDAOCC.ParametrosDAO;
import capaDAOCC.TiendaDAO;
import capaModeloCC.Tienda;
import utilidadesCC.ClientesHttp;

/**
 * Coordina la consulta y el registro de entrada a tienda de un domiciliario desde la app móvil.
 *
 * Ruta: /ProyectoPizzaAmericana/RegistrarEntradaDomiciliarioApp   Metodos: GET, POST.
 * Acciones soportadas (parametro "accion"):
 *   - info_tienda: devuelve coordenadas y radio configurado de la tienda.
 *   - consultar:   verifica distancia, que no tenga pedidos pendientes en POS y que su estado
 *                  actual en tienda sea en ruta (estadodomiciliario == 1).
 *   - registrar:   realiza las mismas validaciones y ejecuta CambiarEstadoDomiciliario en tienda.
 */
@WebServlet("/RegistrarEntradaDomiciliarioApp")
public class RegistrarEntradaDomiciliarioApp extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Pattern CLAVE_VALIDA = Pattern.compile("^[A-Za-z0-9]{3,20}$");
	private static final int RADIO_SERVIDOR_DEFECTO_METROS = 150;
	private static final RequestConfig TIENDA_TIMEOUTS = RequestConfig.custom()
			.setConnectTimeout(5000)
			.setSocketTimeout(8000)
			.setConnectionRequestTimeout(4000)
			.build();

	@Override
	protected void doGet(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		response.addHeader("Access-Control-Allow-Origin", "*");
		response.setContentType("application/json; charset=UTF-8");
		request.setCharacterEncoding("UTF-8");

		final Logger logger = Logger.getLogger("log_file");
		final PrintWriter out = response.getWriter();

		final String accion = limpiarTexto(request.getParameter("accion"), "registrar").toLowerCase();
		final int idTienda = parsearEntero(request.getParameter("idtienda"), 0);
		final String claveUsuario = limpiarTexto(request.getParameter("claveusuario"), "");

		if (idTienda <= 0) {
			out.write(error("TIENDA_INVALIDA", "Tienda inválida."));
			return;
		}

		final Tienda tienda = buscarTiendaFuncional(idTienda);
		if (tienda == null) {
			out.write(error("TIENDA_NO_ENCONTRADA", "No se encontró la tienda solicitada."));
			return;
		}

		if (Math.abs(tienda.getLatitud()) < 0.0001 || Math.abs(tienda.getLongitud()) < 0.0001) {
			out.write(error("TIENDA_SIN_COORDENADAS", "La tienda aún no tiene coordenadas configuradas."));
			return;
		}

		final int radioServidor = obtenerRadioServidor();

		if ("info_tienda".equals(accion)) {
			final JSONObject resp = new JSONObject();
			resp.put("resultado", "ok");
			resp.put("codigo", "INFO_TIENDA");
			resp.put("idtienda", Integer.valueOf(tienda.getIdTienda()));
			resp.put("tienda", valorSeguro(tienda.getNombreTienda()));
			resp.put("latitud", Double.valueOf(tienda.getLatitud()));
			resp.put("longitud", Double.valueOf(tienda.getLongitud()));
			resp.put("radio_servidor_metros", Integer.valueOf(radioServidor));
			out.write(resp.toJSONString());
			return;
		}

		if (!CLAVE_VALIDA.matcher(claveUsuario).matches()) {
			out.write(error("CLAVE_INVALIDA", "Clave de usuario inválida."));
			return;
		}

		final double latDom = parsearDouble(request.getParameter("latitud"), Double.NaN);
		final double lonDom = parsearDouble(request.getParameter("longitud"), Double.NaN);
		if (!esCoordenadaValida(latDom, lonDom)) {
			out.write(error("UBICACION_INVALIDA", "Ubicación GPS inválida para validar el ingreso."));
			return;
		}

		final double distanciaMetros = distanciaMetros(latDom, lonDom, tienda.getLatitud(), tienda.getLongitud());
		if (distanciaMetros > radioServidor) {
			final JSONObject resp = errorJson("FUERA_DE_RADIO",
					"No estás dentro del radio permitido de la tienda.");
			resp.put("distancia_metros", Long.valueOf(Math.round(distanciaMetros)));
			resp.put("radio_servidor_metros", Integer.valueOf(radioServidor));
			out.write(resp.toJSONString());
			return;
		}

		final String baseUrlTienda = normalizarBaseUrl(tienda.getUrl());
		if (baseUrlTienda.isEmpty()) {
			out.write(error("TIENDA_SIN_URL", "La tienda no tiene URL configurada."));
			return;
		}

		try {
			// 1. Verificar en el POS que no tenga pedidos pendientes en ruta
			final JSONObject conteoJson = ejecutarGetJson(
					baseUrlTienda + "ConsultarConteoPedidosDomiciliario?claveusuario="
							+ claveUsuario + "&idtienda=" + idTienda);
			if (conteoJson == null || !"ok".equalsIgnoreCase(String.valueOf(conteoJson.get("resultado")))) {
				out.write(error("ERROR_TIENDA",
						"No fue posible validar tus pedidos en el punto de venta."));
				return;
			}
			final int pendientes = parsearEntero(String.valueOf(conteoJson.get("pendientes")), -1);
			if (pendientes < 0) {
				out.write(error("ERROR_TIENDA",
						"No se pudo verificar el conteo de pedidos en tienda."));
				return;
			}
			if (pendientes > 0) {
				final JSONObject resp = errorJson("PEDIDOS_PENDIENTES",
						"Aún tienes " + pendientes + " pedido(s) pendiente(s) por entregar en el sistema.");
				resp.put("pendientes", Integer.valueOf(pendientes));
				out.write(resp.toJSONString());
				return;
			}

			// 2. Resolver idusuario y estadoDomiciliario en la tienda
			final JSONObject usuarioJson = ejecutarGetJson(
					baseUrlTienda + "ValidarIngreso?claverapida=" + claveUsuario);
			if (usuarioJson == null) {
				out.write(error("ERROR_TIENDA",
						"El punto de venta no respondió al verificar el usuario."));
				return;
			}
			final int idUsuario = parsearEntero(String.valueOf(usuarioJson.get("idusuario")), 0);
			if (idUsuario <= 0) {
				out.write(error("USUARIO_NO_HABILITADO",
						"Tu usuario no está habilitado para registro automático en esta tienda."));
				return;
			}

			final int estadoDomiciliario = parsearEntero(
					String.valueOf(usuarioJson.get("estadodomiciliario")), -1);
			if (estadoDomiciliario == 0) {
				final JSONObject resp = new JSONObject();
				resp.put("resultado", "ok");
				resp.put("codigo", "YA_EN_TIENDA");
				resp.put("puede_ingresar", Boolean.FALSE);
				resp.put("tienda", valorSeguro(tienda.getNombreTienda()));
				resp.put("mensaje", "Ya te encuentras registrado en tienda.");
				out.write(resp.toJSONString());
				return;
			}

			if ("consultar".equals(accion)) {
				final JSONObject resp = new JSONObject();
				resp.put("resultado", "ok");
				resp.put("codigo", "PENDIENTE_ENTRADA");
				resp.put("puede_ingresar", Boolean.TRUE);
				resp.put("tienda", valorSeguro(tienda.getNombreTienda()));
				resp.put("distancia_metros", Long.valueOf(Math.round(distanciaMetros)));
				out.write(resp.toJSONString());
				return;
			}

			// 3. Registrar entrada en la tienda
			final JSONObject entradaJson = ejecutarGetJson(
					baseUrlTienda + "CambiarEstadoDomiciliario?idusuario=" + idUsuario);
			if (entradaJson == null
					|| !"exitoso".equalsIgnoreCase(String.valueOf(entradaJson.get("resultado")))) {
				out.write(error("ERROR_TIENDA",
						"No se pudo registrar el ingreso en el punto de venta. Hazlo en la pantalla de la tienda."));
				return;
			}

			final String hora = new SimpleDateFormat("hh:mm a").format(new Date());
			final String nombre = limpiarTexto(
					usuarioJson.get("nombrelargo") != null ? String.valueOf(usuarioJson.get("nombrelargo")) : "",
					"");
			logger.info("ENTRADA_DOM_APP|ok|tienda=" + idTienda + "|idusuario=" + idUsuario
					+ "|dist_m=" + Math.round(distanciaMetros));

			final JSONObject resp = new JSONObject();
			resp.put("resultado", "ok");
			resp.put("codigo", "ENTRADA_REGISTRADA");
			resp.put("puede_ingresar", Boolean.FALSE);
			resp.put("tienda", valorSeguro(tienda.getNombreTienda()));
			resp.put("nombre", nombre);
			resp.put("hora", hora);
			resp.put("distancia_metros", Long.valueOf(Math.round(distanciaMetros)));
			resp.put("mensaje", "Ingreso registrado en " + valorSeguro(tienda.getNombreTienda()) + " (" + hora + ").");
			out.write(resp.toJSONString());
		} catch (final Exception e) {
			logger.error("Error en RegistrarEntradaDomiciliarioApp tienda=" + idTienda + ": " + e.toString());
			out.write(error("ERROR_SERVIDOR",
					"No se pudo completar el ingreso automático. Realízalo en la pantalla de la tienda."));
		}
	}

	@Override
	protected void doPost(final HttpServletRequest request, final HttpServletResponse response)
			throws ServletException, IOException {
		doGet(request, response);
	}

	private static Tienda buscarTiendaFuncional(final int idTienda) {
		final ArrayList<Tienda> tiendas = TiendaDAO.obtenerTiendasFuncionales();
		if (tiendas != null) {
			for (final Tienda t : tiendas) {
				if (t != null && t.getIdTienda() == idTienda) {
					return t;
				}
			}
		}
		return null;
	}

	private static int obtenerRadioServidor() {
		try {
			final int val = ParametrosDAO.retornarValorNumerico("RADIOENTRADADOMICILIARIO");
			if (val > 0) {
				return val;
			}
		} catch (final Exception ignored) {
		}
		return RADIO_SERVIDOR_DEFECTO_METROS;
	}

	private static JSONObject ejecutarGetJson(final String url) {
		final CloseableHttpClient client = ClientesHttp.apache();
		final HttpGet req = new HttpGet(url);
		req.setConfig(TIENDA_TIMEOUTS);
		try {
			final HttpResponse res = client.execute(req);
			String cuerpo = "";
			try {
				if (res.getEntity() != null) {
					cuerpo = EntityUtils.toString(res.getEntity(), StandardCharsets.UTF_8);
				}
			} finally {
				EntityUtils.consumeQuietly(res.getEntity());
			}
			if (cuerpo == null || cuerpo.trim().isEmpty()) {
				return null;
			}
			final Object parsed = new JSONParser().parse(cuerpo.trim());
			return (parsed instanceof JSONObject) ? (JSONObject) parsed : null;
		} catch (final Exception e) {
			return null;
		}
	}

	private static double distanciaMetros(final double lat1, final double lon1, final double lat2, final double lon2) {
		final double r = 6371000.0;
		final double dLat = Math.toRadians(lat2 - lat1);
		final double dLon = Math.toRadians(lon2 - lon1);
		final double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
		final double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
		return r * c;
	}

	private static boolean esCoordenadaValida(final double lat, final double lon) {
		return !Double.isNaN(lat) && !Double.isNaN(lon)
				&& !Double.isInfinite(lat) && !Double.isInfinite(lon)
				&& Math.abs(lat) > 0.0001 && Math.abs(lon) > 0.0001
				&& Math.abs(lat) <= 90.0 && Math.abs(lon) <= 180.0;
	}

	private static String normalizarBaseUrl(final String url) {
		if (url == null) {
			return "";
		}
		final String limpia = url.trim();
		if (limpia.isEmpty()) {
			return "";
		}
		return limpia.endsWith("/") ? limpia : (limpia + "/");
	}

	private static int parsearEntero(final String val, final int defecto) {
		if (val == null || val.trim().isEmpty()) {
			return defecto;
		}
		try {
			return Integer.parseInt(val.trim());
		} catch (final Exception e) {
			return defecto;
		}
	}

	private static double parsearDouble(final String val, final double defecto) {
		if (val == null || val.trim().isEmpty()) {
			return defecto;
		}
		try {
			return Double.parseDouble(val.trim());
		} catch (final Exception e) {
			return defecto;
		}
	}

	private static String limpiarTexto(final String val, final String defecto) {
		if (val == null) {
			return defecto;
		}
		final String t = val.trim();
		return t.isEmpty() ? defecto : t;
	}

	private static String valorSeguro(final String val) {
		return val == null ? "" : val.trim();
	}

	private static JSONObject errorJson(final String codigo, final String mensaje) {
		final JSONObject json = new JSONObject();
		json.put("resultado", "error");
		json.put("codigo", codigo);
		json.put("mensaje", mensaje);
		return json;
	}

	private static String error(final String codigo, final String mensaje) {
		return errorJson(codigo, mensaje).toJSONString();
	}
}
