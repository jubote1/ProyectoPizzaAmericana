package capaControladorCC;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import capaDAOCC.TiendaDAO;
import capaModeloCC.Tienda;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Consulta en paralelo el endpoint ConsultarEstadosPedidoTienda de todas las
 * tiendas funcionales (excluyendo Bodega) y consolida los resultados en un
 * unico JSON para la pantalla EstadosPedidosTienda.html.
 *
 * Incluye timeouts cortos por tienda y un micro-cache de 5 segundos para
 * evitar saturar los POS si varios asesores consultan simultaneamente.
 */
public class EstadosPedidosTodasCtrl {

	private static final long CACHE_TTL_MS = 5000L;
	private static final int TIMEOUT_CONEXION_SEG = 3;
	private static final int TIMEOUT_LECTURA_SEG = 4;
	private static final int TIMEOUT_LLAMADA_SEG = 5;
	private static final int TIMEOUT_GLOBAL_SEG = 6;
	private static final int ID_TIENDA_BODEGA = 12;

	private static final Object CACHE_LOCK = new Object();
	private static volatile String cachedJson = null;
	private static volatile long cachedAtMs = 0L;

	private static class ResultadoTienda {
		String nombreTienda;
		boolean ok;
		JSONArray pedidos = new JSONArray();
	}

	/**
	 * Retorna el JSON consolidado de todas las tiendas activas usando un
	 * micro-cache compartido de 5 segundos.
	 */
	public static String consultarTodas() {
		long ahoraMs = System.currentTimeMillis();
		if (cachedJson != null && (ahoraMs - cachedAtMs) < CACHE_TTL_MS) {
			return cachedJson;
		}
		synchronized (CACHE_LOCK) {
			ahoraMs = System.currentTimeMillis();
			if (cachedJson != null && (ahoraMs - cachedAtMs) < CACHE_TTL_MS) {
				return cachedJson;
			}
			String nuevoJson = consultarEnVivo();
			cachedJson = nuevoJson;
			cachedAtMs = System.currentTimeMillis();
			return nuevoJson;
		}
	}

	@SuppressWarnings("unchecked")
	private static String consultarEnVivo() {
		final Logger logger = Logger.getLogger("log_file");
		final ArrayList<Tienda> funcionales = TiendaDAO.obtenerTiendasFuncionales();
		final List<Tienda> tiendasObjetivo = new ArrayList<>();
		for (Tienda t : funcionales) {
			if (t.getIdTienda() == ID_TIENDA_BODEGA) {
				continue;
			}
			if (t.getUrl() == null || t.getUrl().trim().isEmpty()) {
				continue;
			}
			tiendasObjetivo.add(t);
		}

		final OkHttpClient client = utilidadesCC.ClientesHttp.ok().newBuilder()
				.connectTimeout(TIMEOUT_CONEXION_SEG, TimeUnit.SECONDS)
				.readTimeout(TIMEOUT_LECTURA_SEG, TimeUnit.SECONDS)
				.callTimeout(TIMEOUT_LLAMADA_SEG, TimeUnit.SECONDS)
				.build();

		final List<JSONObject> pedidosConsolidados = new ArrayList<>();
		final JSONArray tiendasError = new JSONArray();
		int tiendasOk = 0;

		if (!tiendasObjetivo.isEmpty()) {
			final int poolSize = Math.min(12, tiendasObjetivo.size());
			final ExecutorService executor = Executors.newFixedThreadPool(poolSize);
			final List<Callable<ResultadoTienda>> tasks = new ArrayList<>();

			for (final Tienda tienda : tiendasObjetivo) {
				tasks.add(() -> consultarUnaTienda(client, tienda, logger));
			}

			try {
				final List<Future<ResultadoTienda>> futures = executor.invokeAll(tasks, TIMEOUT_GLOBAL_SEG,
						TimeUnit.SECONDS);
				for (int i = 0; i < futures.size(); i++) {
					final Future<ResultadoTienda> f = futures.get(i);
					final Tienda t = tiendasObjetivo.get(i);
					if (f.isDone() && !f.isCancelled()) {
						try {
							final ResultadoTienda res = f.get();
							if (res.ok) {
								tiendasOk++;
								for (Object obj : res.pedidos) {
									if (obj instanceof JSONObject) {
										pedidosConsolidados.add((JSONObject) obj);
									}
								}
							} else {
								tiendasError.add(res.nombreTienda);
							}
						} catch (Exception e) {
							logger.error("EstadosPedidosTodasCtrl tienda " + t.getNombreTienda() + ": " + e.toString());
							tiendasError.add(t.getNombreTienda());
						}
					} else {
						tiendasError.add(t.getNombreTienda());
					}
				}
			} catch (Exception e) {
				logger.error("EstadosPedidosTodasCtrl invokeAll: " + e.toString());
				for (Tienda t : tiendasObjetivo) {
					tiendasError.add(t.getNombreTienda());
				}
			} finally {
				executor.shutdownNow();
			}
		}

		// Ordenar del pedido mas reciente al mas antiguo para facilitar la lectura al asesor.
		Collections.sort(pedidosConsolidados, new Comparator<JSONObject>() {
			@Override
			public int compare(JSONObject a, JSONObject b) {
				String ha = a.get("horapedido") == null ? "" : a.get("horapedido").toString();
				String hb = b.get("horapedido") == null ? "" : b.get("horapedido").toString();
				return hb.compareTo(ha);
			}
		});

		final JSONArray pedidosJson = new JSONArray();
		pedidosJson.addAll(pedidosConsolidados);

		final JSONObject respuesta = new JSONObject();
		respuesta.put("pedidos", pedidosJson);
		respuesta.put("tiendas_ok", tiendasOk);
		respuesta.put("tiendas_total", tiendasObjetivo.size());
		respuesta.put("tiendas_error", tiendasError);
		return respuesta.toJSONString();
	}

	@SuppressWarnings("unchecked")
	private static ResultadoTienda consultarUnaTienda(OkHttpClient client, Tienda tienda, Logger logger) {
		final ResultadoTienda res = new ResultadoTienda();
		res.nombreTienda = tienda.getNombreTienda();
		res.ok = false;

		try {
			String baseUrl = tienda.getUrl().trim();
			if (!baseUrl.endsWith("/")) {
				baseUrl = baseUrl + "/";
			}
			final String dsn = tienda.getDsnTienda() == null ? ""
					: URLEncoder.encode(tienda.getDsnTienda().trim(), StandardCharsets.UTF_8.name());
			final String url = baseUrl + "ConsultarEstadosPedidoTienda?dsnodbc=" + dsn + "&pos=" + tienda.getPos();

			final Request req = new Request.Builder().url(url).build();
			try (Response httpResp = client.newCall(req).execute()) {
				if (httpResp.isSuccessful() && httpResp.body() != null) {
					final String body = httpResp.body().string();
					if (body != null && !body.trim().isEmpty()) {
						final Object parsed = new JSONParser().parse(body);
						if (parsed instanceof JSONArray) {
							final JSONArray arr = (JSONArray) parsed;
							for (Object item : arr) {
								if (item instanceof JSONObject) {
									final JSONObject fila = (JSONObject) item;
									fila.put("idtienda", tienda.getIdTienda());
									fila.put("tienda", tienda.getNombreTienda());
									res.pedidos.add(fila);
								}
							}
							res.ok = true;
						}
					}
				}
			}
		} catch (Exception e) {
			logger.error("EstadosPedidosTodasCtrl consultarUnaTienda (" + tienda.getNombreTienda() + "): "
					+ e.toString());
		}
		return res;
	}
}
