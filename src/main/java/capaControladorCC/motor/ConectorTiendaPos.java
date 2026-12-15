package capaControladorCC.motor;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import capaDAOCC.ClienteDAO;
import capaDAOCC.MarcacionPedidoDAO;
import capaDAOCC.PedidoDAO;
import capaModeloCC.Cliente;
import capaModeloCC.DomicilioTercerizado;
import capaModeloCC.MarcacionPedido;
import capaModeloCC.motor.MotorResultado;
import capaModeloCC.motor.MotorSolicitud;
import conexionCC.ConexionBaseDatos;

/**
 * Conector de Despacho Directo a Tienda (Etapa 3 - Piloto Manrique).
 *
 * Envia el pedido cotizado por el motor nuevo directamente al servicio FinalizarPedidoPixel
 * de la tienda seleccionada, utilizando los codigos de producto nativos de pos_central y
 * su jerarquia maestra/hijas (POS = 1), ELIMINANDO la tabla de homologacion (7.801 filas).
 */
public class ConectorTiendaPos {

	private static final Gson GSON = new Gson();
	private static final int TIMEOUT_CONEXION_MS = 12_000;
	private static final int TIMEOUT_LECTURA_MS = 45_000;
	private static final int TIMEOUT_CONSULTA_COMANDA_MS = 8_000;

	public static class DespachoResultado {
		public boolean exito = false;
		public int numeroFactura = 0;
		public int memberCode = 0;
		public boolean creoCliente = false;
		public String mensaje = "";
		public String respuestaCruda = "";
		public int codigoHttp = 0;
	}

	/**
	 * Construye el payload JSON nativo para POS Pizza Americana (POS = 1) y lo envia a la tienda.
	 */
	public static DespachoResultado despachar(Connection con, int idPedidoCentral, int idTienda, Cliente cliente,
			MotorSolicitud solicitud, MotorResultado resultado, int idFormaPagoTienda, double valorFormaPago,
			String usuario, double tiempoPedido, String origen) {
		return despachar(con, idPedidoCentral, idTienda, cliente, solicitud, resultado, idFormaPagoTienda, valorFormaPago,
				usuario, tiempoPedido, origen, "", "", 0);
	}

	/**
	 * Despacho con doble trazabilidad transitoria (ID Central tradicional + ID Nuevo Motor + Plataforma).
	 */
	public static DespachoResultado despachar(Connection con, int idPedidoCentral, int idTienda, Cliente cliente,
			MotorSolicitud solicitud, MotorResultado resultado, int idFormaPagoTienda, double valorFormaPago,
			String usuario, double tiempoPedido, String origen, String idPedidoAlt, String plataforma, int idPedidoPos) {

		DespachoResultado dr = new DespachoResultado();
		String urlTienda = "";
		String dsnTienda = "PixelServicio";
		int pos = 1;

		try {
			// 1. Obtener URL y configuracion de la tienda
			String sqlT = "select url, dsn, pos from pizzaamericana.tienda where idtienda = ?";
			try (PreparedStatement ps = con.prepareStatement(sqlT)) {
				ps.setInt(1, idTienda);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						urlTienda = rs.getString("url");
						dsnTienda = rs.getString("dsn");
						pos = rs.getInt("pos");
					} else {
						dr.mensaje = "Tienda " + idTienda + " no encontrada.";
						return dr;
					}
				}
			}

			if (urlTienda == null || urlTienda.trim().isEmpty()) {
				dr.mensaje = "La tienda " + idTienda + " no tiene URL configurada.";
				return dr;
			}
			urlTienda = urlTienda.trim();
			if (!urlTienda.endsWith("/")) {
				urlTienda += "/";
			}

			Map<Integer, String> posTipo = cargarTiposProductoPos(con);
			Map<String, Object> mapPedido = construirMapaPayload(
					idPedidoCentral, cliente, solicitud, resultado, idFormaPagoTienda, valorFormaPago,
					usuario, tiempoPedido, origen, idPedidoAlt, plataforma, idPedidoPos,
					dsnTienda, pos, "N", "", posTipo);

			String payloadJson = GSON.toJson(mapPedido);

			// 5. Enviar HTTP POST a FinalizarPedidoPixel
			String endpoint = urlTienda + "FinalizarPedidoPixel";
			String postData = "datos=" + URLEncoder.encode(payloadJson, "UTF-8");

			long inicioIntentoMs = System.currentTimeMillis();
			URL url = new URL(endpoint);
			HttpURLConnection http = (HttpURLConnection) url.openConnection();
			http.setRequestMethod("POST");
			http.setDoOutput(true);
			http.setConnectTimeout(TIMEOUT_CONEXION_MS);
			http.setReadTimeout(TIMEOUT_LECTURA_MS);
			http.setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8");
			http.setRequestProperty("Accept", "application/json");

			try (OutputStream os = http.getOutputStream()) {
				os.write(postData.getBytes(StandardCharsets.UTF_8));
			}

			dr.codigoHttp = http.getResponseCode();
			StringBuilder respSb = new StringBuilder();
			try (BufferedReader br = new BufferedReader(new InputStreamReader(
					(dr.codigoHttp >= 200 && dr.codigoHttp < 300) ? http.getInputStream() : http.getErrorStream(),
					StandardCharsets.UTF_8))) {
				String l;
				while ((l = br.readLine()) != null) {
					respSb.append(l);
				}
			}
			http.disconnect();

			dr.respuestaCruda = respSb.toString().trim();

			// 6. Procesar respuesta de la tienda
			if (dr.codigoHttp >= 200 && dr.codigoHttp < 300 && !dr.respuestaCruda.isEmpty()) {
				JsonElement parsed = JsonParser.parseString(dr.respuestaCruda);
				if (parsed.isJsonArray() && parsed.getAsJsonArray().size() > 0) {
					JsonObject itemResp = parsed.getAsJsonArray().get(0).getAsJsonObject();
					dr.numeroFactura = itemResp.has("numerofactura") ? itemResp.get("numerofactura").getAsInt() : 0;
					dr.memberCode = itemResp.has("membercode") ? itemResp.get("membercode").getAsInt() : 0;
					dr.creoCliente = itemResp.has("creacliente") && itemResp.get("creacliente").getAsBoolean();

					if (dr.numeroFactura > 0) {
						dr.exito = true;
						dr.mensaje = "Pedido insertado exitosamente en tienda con comanda #" + dr.numeroFactura;

						// Actualizar estado en central: enviadopixel = 1, numposheader = numeroFactura
						actualizarEstadoCentral(con, idPedidoCentral, dr.numeroFactura, idPedidoPos);
					} else {
						int comandaRecuperada = verificarComandaExistenteEnTienda(
								con, idPedidoCentral, idTienda, urlTienda, dsnTienda, pos, cliente, inicioIntentoMs);
						if (comandaRecuperada > 0) {
							dr.numeroFactura = comandaRecuperada;
							dr.exito = true;
							dr.mensaje = "Pedido confirmado en tienda con comanda #" + dr.numeroFactura
									+ " (había ingresado en el intento previo).";
							actualizarEstadoCentral(con, idPedidoCentral, dr.numeroFactura, idPedidoPos);
						} else {
							dr.exito = false;
							dr.mensaje = "La tienda respondió sin generar número de comanda (numerofactura="
									+ dr.numeroFactura
									+ "). Puede deberse a que el pedido ya había entrado en un intento previo por timeout o a un fallo local en POS al crear el encabezado.";
						}
					}
				} else {
					dr.exito = false;
					dr.mensaje = "Respuesta no esperada de la tienda: " + dr.respuestaCruda;
				}
			} else {
				dr.exito = false;
				dr.mensaje = "Error HTTP " + dr.codigoHttp + " comunicandose con tienda: " + dr.respuestaCruda;
			}

		} catch (SocketTimeoutException ste) {
			int comandaRecuperada = verificarComandaExistenteEnTienda(
					con, idPedidoCentral, idTienda, urlTienda, dsnTienda, pos, cliente, System.currentTimeMillis() - TIMEOUT_LECTURA_MS);
			if (comandaRecuperada > 0) {
				dr.numeroFactura = comandaRecuperada;
				dr.exito = true;
				dr.mensaje = "Pedido confirmado en tienda con comanda #" + dr.numeroFactura
						+ " (recuperado tras respuesta lenta de la tienda).";
				actualizarEstadoCentral(con, idPedidoCentral, dr.numeroFactura, idPedidoPos);
			} else {
				dr.exito = false;
				dr.mensaje = "Excepcion en despacho directo a tienda (Read timed out tras "
						+ (TIMEOUT_LECTURA_MS / 1000) + "s): " + ste.getMessage();
			}
		} catch (Throwable t) {
			dr.exito = false;
			dr.mensaje = "Excepcion en despacho directo a tienda: " + t.getMessage();
		}

		if (!dr.exito) {
			registrarFalloDespacho(con, idPedidoCentral, idPedidoPos, idTienda,
					dr.codigoHttp, dr.mensaje, dr.respuestaCruda);
		}

		return dr;
	}

	private static void registrarFalloDespacho(Connection con, int idPedidoCentral, int idPedidoPos, int idTienda,
			int codigoHttp, String mensaje, String respuestaCruda) {
		if (con == null) {
			return;
		}
		String detalle = "ped=" + idPedidoCentral
				+ (idPedidoPos > 0 ? " pos=" + idPedidoPos : "")
				+ " http=" + codigoHttp
				+ " " + (mensaje != null ? mensaje : "");
		if (respuestaCruda != null && !respuestaCruda.isEmpty() && detalle.length() < 95) {
			detalle += " resp=" + respuestaCruda;
		}
		if (detalle.length() > 120) {
			detalle = detalle.substring(0, 120);
		}
		String sql = "insert into pizzaamericana.log_uso_servicio (servicio, ip, user_agent, referer, metodo, detalle) values (?, ?, ?, ?, ?, ?)";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, "ConectorTiendaPos-FALLO");
			ps.setString(2, "tienda:" + idTienda);
			ps.setString(3, "FinalizarPedidoPixel");
			ps.setString(4, "idpedido=" + idPedidoCentral);
			ps.setString(5, "POST");
			ps.setString(6, detalle);
			ps.executeUpdate();
		} catch (Exception ignorada) {
		}
	}

	private static void actualizarEstadoCentral(Connection con, int idPedidoCentral, int numFactura, int idPedidoPos) {
		String sql = "update pizzaamericana.pedido set enviadopixel = 1, numposheader = ?, fechaenviotienda = current_timestamp, "
				+ "idestadopedido = 2, fechafinalizacion = current_timestamp where idpedido = ?";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, numFactura);
			ps.setInt(2, idPedidoCentral);
			ps.executeUpdate();
		} catch (Exception ignorada) {
		}

		// Actualizar estado en pos_central para reflejar que la comanda/factura fue generada
		try {
			String sqlPos = "update pos_central.pedido set idestado = 2, factura_generada = 1 where "
					+ (idPedidoPos > 0 ? "idpedidotienda = ?" : "idpedidocontact = ?");
			try (PreparedStatement psPos = con.prepareStatement(sqlPos)) {
				psPos.setInt(1, idPedidoPos > 0 ? idPedidoPos : idPedidoCentral);
				psPos.executeUpdate();
			}
		} catch (Exception ignorada) {
		}
	}

	/**
	 * Cuando el despacho a tienda sufre timeout de lectura o la tienda devuelve numerofactura=0
	 * (tipicamente por proteccion anti-duplicados tras un timeout previo), consulta de solo lectura
	 * el listado actual de la tienda para verificar si la comanda si fue grabada e identificar su numero.
	 */
	public static int verificarComandaExistenteEnTienda(Connection con, int idPedidoCentral, int idTienda,
			String urlTienda, String dsnTienda, int pos, Cliente cliente, long inicioIntentoMs) {
		if (con == null || idPedidoCentral <= 0 || urlTienda == null || urlTienda.trim().isEmpty()) {
			return 0;
		}
		try {
			String telFijo = cliente != null ? normalizarDigitosTelefono(cliente.getTelefono()) : "";
			String telCel = cliente != null ? normalizarDigitosTelefono(cliente.getTelefonoCelular()) : "";
			long fechaInsercionMs = 0L;

			String sqlInfo = "SELECT p.fechainsercion, c.telefono, c.telefono_celular "
					+ "FROM pizzaamericana.pedido p "
					+ "LEFT JOIN pizzaamericana.cliente c ON c.idcliente = p.idcliente "
					+ "WHERE p.idpedido = ? LIMIT 1";
			try (PreparedStatement ps = con.prepareStatement(sqlInfo)) {
				ps.setInt(1, idPedidoCentral);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						Timestamp ts = rs.getTimestamp("fechainsercion");
						if (ts != null) {
							fechaInsercionMs = ts.getTime();
						}
						if (telFijo.length() < 7) {
							telFijo = normalizarDigitosTelefono(rs.getString("telefono"));
						}
						if (telCel.length() < 7) {
							telCel = normalizarDigitosTelefono(rs.getString("telefono_celular"));
						}
					}
				}
			}

			if (telFijo.length() < 7 && telCel.length() < 7) {
				return 0;
			}

			String baseUrl = urlTienda.trim();
			if (!baseUrl.endsWith("/")) {
				baseUrl += "/";
			}
			String dsn = (dsnTienda != null && !dsnTienda.trim().isEmpty()) ? dsnTienda.trim() : "PixelServicio";
			int posVal = pos > 0 ? pos : 1;
			String consultaUrl = baseUrl + "ConsultarEstadosPedidoTienda?dsnodbc="
					+ URLEncoder.encode(dsn, "UTF-8") + "&pos=" + posVal;

			HttpURLConnection http = (HttpURLConnection) new URL(consultaUrl).openConnection();
			http.setRequestMethod("GET");
			http.setConnectTimeout(5_000);
			http.setReadTimeout(TIMEOUT_CONSULTA_COMANDA_MS);
			http.setRequestProperty("Accept", "application/json");
			if (http.getResponseCode() < 200 || http.getResponseCode() >= 300) {
				http.disconnect();
				return 0;
			}

			StringBuilder sb = new StringBuilder();
			try (BufferedReader br = new BufferedReader(
					new InputStreamReader(http.getInputStream(), StandardCharsets.UTF_8))) {
				String l;
				while ((l = br.readLine()) != null) {
					sb.append(l);
				}
			}
			http.disconnect();

			String crudo = sb.toString().trim();
			if (crudo.isEmpty()) {
				return 0;
			}
			JsonElement root = JsonParser.parseString(crudo);
			if (!root.isJsonArray()) {
				return 0;
			}

			long refTiempoMs = fechaInsercionMs > 0 ? fechaInsercionMs : inicioIntentoMs;
			long ahoraMs = System.currentTimeMillis();
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			int mejorTransaccion = 0;
			long mejorDelta = Long.MAX_VALUE;

			JsonArray arr = root.getAsJsonArray();
			for (JsonElement el : arr) {
				if (!el.isJsonObject()) {
					continue;
				}
				JsonObject obj = el.getAsJsonObject();
				int transaccion = obj.has("transaccion") && !obj.get("transaccion").isJsonNull()
						? obj.get("transaccion").getAsInt()
						: 0;
				if (transaccion <= 0) {
					continue;
				}
				String tomador = obj.has("tomadordepedido") && !obj.get("tomadordepedido").isJsonNull()
						? obj.get("tomadordepedido").getAsString().trim().toUpperCase()
						: "";
				boolean esContact = tomador.contains("CONTACT") || (posVal == 2 && tomador.isEmpty());
				if (!esContact) {
					continue;
				}
				String telItem = obj.has("telefono") && !obj.get("telefono").isJsonNull()
						? normalizarDigitosTelefono(obj.get("telefono").getAsString())
						: "";
				if (telItem.length() < 7 || (!telItem.equals(telFijo) && !telItem.equals(telCel))) {
					continue;
				}
				String horaStr = obj.has("horapedido") && !obj.get("horapedido").isJsonNull()
						? obj.get("horapedido").getAsString().trim()
						: "";
				if (horaStr.isEmpty()) {
					continue;
				}
				Date dt = sdf.parse(horaStr);
				long horaMs = dt.getTime();
				boolean enVentanaCreacion = fechaInsercionMs > 0
						&& horaMs >= (fechaInsercionMs - 15_000L)
						&& horaMs <= (fechaInsercionMs + 180_000L);
				boolean enVentanaIntento = inicioIntentoMs > 0
						&& horaMs >= (inicioIntentoMs - 15_000L)
						&& horaMs <= (ahoraMs + 60_000L);
				if (!enVentanaCreacion && !enVentanaIntento) {
					continue;
				}
				if (comandaYaAsociadaAOtroPedido(con, idTienda, transaccion, idPedidoCentral)) {
					continue;
				}
				long delta = Math.abs(horaMs - refTiempoMs);
				if (delta < mejorDelta) {
					mejorDelta = delta;
					mejorTransaccion = transaccion;
				}
			}
			return mejorTransaccion;
		} catch (Exception e) {
			System.err.println("Advertencia verificando comanda existente en tienda para #"
					+ idPedidoCentral + ": " + e.getMessage());
			return 0;
		}
	}

	private static boolean comandaYaAsociadaAOtroPedido(Connection con, int idTienda, int numComanda,
			int idPedidoCentralActual) {
		String sql = "SELECT COUNT(*) FROM pizzaamericana.pedido "
				+ "WHERE idtienda = ? AND fechapedido = current_date() "
				+ "AND numposheader = ? AND idpedido <> ?";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, idTienda);
			ps.setInt(2, numComanda);
			ps.setInt(3, idPedidoCentralActual);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() && rs.getInt(1) > 0;
			}
		} catch (Exception e) {
			return false;
		}
	}

	private static String normalizarDigitosTelefono(String raw) {
		if (raw == null) {
			return "";
		}
		return raw.replaceAll("\\D", "");
	}

	/**
	 * Verifica si un pedido fue originado por el Nuevo Motor (CC-NUEVO) y posee sus líneas
	 * persistidas en pos_central.detalle_pedido, de modo que FinalizarPedido pueda despacharlo
	 * con los códigos nativos del POS en lugar de re-traducir por homologacion_producto.
	 */
	public static boolean esPedidoMotorNuevoEnPosCentral(int idPedidoCentral) {
		if (idPedidoCentral <= 0) {
			return false;
		}
		String sql = "SELECT COUNT(*) "
				+ "FROM pizzaamericana.pedido p "
				+ "JOIN pos_central.pedido pc ON pc.idpedidocontact = p.idpedido "
				+ "JOIN pos_central.detalle_pedido pd ON pd.idpedidotienda = pc.idpedidotienda "
				+ "WHERE p.idpedido = ? AND p.fuentepedido = 'CC-NUEVO'";
		try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, idPedidoCentral);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() && rs.getInt(1) > 0;
			}
		} catch (Exception e) {
			return false;
		}
	}

	/**
	 * Construye el JSONArray de 1 elemento esperado por FinalizarPedido / ServicioPagosVirtualesWompi
	 * leyendo el pedido nativo desde pos_central para pedidos del Nuevo Motor (por ej. pagos virtuales aprobados).
	 */
	public static String construirJsonArrayParaFinalizar(int idPedidoCentral, double tiempoPedidoFallback,
			double descuentoFallback, String motivoDescuentoFallback, String urlTienda, String dsnTienda, int pos) {
		try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal()) {
			int idTienda = 0;
			int idCliente = 0;
			int idTipoPedido = 1;
			double totalNeto = 0.0;
			double descuento = descuentoFallback;
			String usuario = "MOTOR";
			double tiempoPedido = tiempoPedidoFallback;
			String programado = "N";
			String horaProgramado = "";
			String origen = "C";
			String fuentePedido = "CC-NUEVO";

			String sqlPed = "SELECT idtienda, idcliente, idtipopedido, total_neto, descuento, usuariopedido, "
					+ "tiempopedido, programado, hora_programado, origen, fuentepedido "
					+ "FROM pizzaamericana.pedido WHERE idpedido = ?";
			try (PreparedStatement ps = con.prepareStatement(sqlPed)) {
				ps.setInt(1, idPedidoCentral);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						return null;
					}
					idTienda = rs.getInt("idtienda");
					idCliente = rs.getInt("idcliente");
					idTipoPedido = rs.getInt("idtipopedido") > 0 ? rs.getInt("idtipopedido") : 1;
					totalNeto = rs.getDouble("total_neto");
					if (rs.getDouble("descuento") > 0) {
						descuento = rs.getDouble("descuento");
					}
					String u = rs.getString("usuariopedido");
					if (u != null && !u.trim().isEmpty()) {
						usuario = u.trim();
					}
					if (rs.getDouble("tiempopedido") > 0) {
						tiempoPedido = rs.getDouble("tiempopedido");
					}
					programado = rs.getString("programado") != null ? rs.getString("programado") : "N";
					horaProgramado = rs.getString("hora_programado") != null ? rs.getString("hora_programado") : "";
					origen = rs.getString("origen") != null ? rs.getString("origen") : "C";
					if (rs.getString("fuentepedido") != null && !rs.getString("fuentepedido").trim().isEmpty()) {
						fuentePedido = rs.getString("fuentepedido").trim();
					}
				}
			}

			int idPedidoPos = 0;
			String sqlPos = "SELECT idpedidotienda, total_neto FROM pos_central.pedido WHERE idpedidocontact = ? LIMIT 1";
			try (PreparedStatement ps = con.prepareStatement(sqlPos)) {
				ps.setInt(1, idPedidoCentral);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						idPedidoPos = rs.getInt("idpedidotienda");
						if (rs.getDouble("total_neto") > 0) {
							totalNeto = rs.getDouble("total_neto");
						}
					}
				}
			}
			if (idPedidoPos <= 0) {
				return null;
			}

			MotorResultado res = new MotorResultado();
			res.estado = MotorResultado.OK;
			res.total = totalNeto;
			res.subtotal = totalNeto;
			res.descuento = descuento;
			res.lineas = new ArrayList<MotorResultado.Linea>();

			String sqlDet = "SELECT iddetalle_pedido, idproducto, cantidad, valorunitario, valortotal, "
					+ "iddetalle_pedido_master, iddetalle_modificador "
					+ "FROM pos_central.detalle_pedido WHERE idpedidotienda = ? ORDER BY iddetalle_pedido";
			try (PreparedStatement ps = con.prepareStatement(sqlDet)) {
				ps.setInt(1, idPedidoPos);
				try (ResultSet rs = ps.executeQuery()) {
					int refCounter = 1;
					Map<Integer, Integer> mapIdDetToRef = new HashMap<Integer, Integer>();
					while (rs.next()) {
						int idDet = rs.getInt("iddetalle_pedido");
						int idMaster = rs.getInt("iddetalle_pedido_master");
						int idMod = rs.getInt("iddetalle_modificador");

						MotorResultado.Linea l = new MotorResultado.Linea();
						l.ref = refCounter++;
						mapIdDetToRef.put(idDet, l.ref);
						l.idproducto = rs.getInt("idproducto");
						l.cantidad = rs.getDouble("cantidad");
						l.valorUnitario = rs.getDouble("valorunitario");
						l.valorTotal = rs.getDouble("valortotal");
						l.refMaster = (idMaster > 0 && mapIdDetToRef.containsKey(idMaster))
								? mapIdDetToRef.get(idMaster)
								: idMaster;
						l.refModificador = (idMod > 0 && mapIdDetToRef.containsKey(idMod))
								? mapIdDetToRef.get(idMod)
								: idMod;
						res.lineas.add(l);
					}
				}
			}
			if (res.lineas.isEmpty()) {
				return null;
			}

			int idFormaPago = 1;
			double valorFormaPago = totalNeto;
			String sqlFP = "SELECT idforma_pago, valorformapago FROM pizzaamericana.pedido_forma_pago WHERE idpedido = ? LIMIT 1";
			try (PreparedStatement ps = con.prepareStatement(sqlFP)) {
				ps.setInt(1, idPedidoCentral);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						idFormaPago = rs.getInt("idforma_pago");
						if (rs.getDouble("valorformapago") > 0) {
							valorFormaPago = rs.getDouble("valorformapago");
						}
					}
				}
			}
			int idFormaPagoTienda = PedidoDAO.obtenerFormaPagoHomologadaTienda(idTienda, idFormaPago);
			if (idFormaPagoTienda <= 0) {
				idFormaPagoTienda = idFormaPago;
			}

			MotorSolicitud solicitud = new MotorSolicitud();
			solicitud.contexto = new MotorSolicitud.Contexto();
			solicitud.contexto.idtienda = idTienda;
			solicitud.contexto.idtipopedido = idTipoPedido;
			solicitud.contexto.programado = "S".equalsIgnoreCase(programado);
			solicitud.contexto.horaProgramado = horaProgramado;
			solicitud.descuentos = new MotorSolicitud.Descuentos();
			solicitud.descuentos.motivoDescuento = motivoDescuentoFallback;

			Cliente cliente = idCliente > 0 ? ClienteDAO.obtenerClienteporID(idCliente) : null;
			DomicilioTercerizado infoDomTerce = PedidoDAO.obtenerInfoDomTercerizadoPedido(idPedidoCentral);
			String domTerc = infoDomTerce != null && infoDomTerce.getDomicilioTercerizado() != null
					? infoDomTerce.getDomicilioTercerizado()
					: "N";
			String empTerc = infoDomTerce != null && infoDomTerce.getEmpresaTercerizada() != null
					? infoDomTerce.getEmpresaTercerizada()
					: "";

			String plataforma = "";
			String altDespacho = "NM";
			MarcacionPedido marPedido = MarcacionPedidoDAO.obtenerMarcacionPedido(idPedidoCentral);
			if (marPedido != null && marPedido.getNombreMarcacion() != null
					&& !marPedido.getNombreMarcacion().trim().isEmpty()) {
				plataforma = formatearPlataformaMarcacion(marPedido.getNombreMarcacion(), marPedido.getMarketplace());
				if (marPedido.getObservacion() != null && !marPedido.getObservacion().trim().isEmpty()) {
					altDespacho = marPedido.getObservacion().trim();
				}
			}

			String origenDespacho = (origen != null && !origen.trim().isEmpty()
					&& !"CC-NUEVO".equalsIgnoreCase(origen.trim()))
							? origen.trim()
							: "C";

			Map<Integer, String> posTipo = cargarTiposProductoPos(con);
			Map<String, Object> mapPedido = construirMapaPayload(
					idPedidoCentral, cliente, solicitud, res, idFormaPagoTienda, valorFormaPago,
					usuario, tiempoPedido, origenDespacho, altDespacho, plataforma, idPedidoPos,
					dsnTienda, pos, domTerc, empTerc, posTipo);
			if (urlTienda != null && !urlTienda.trim().isEmpty()) {
				mapPedido.put("url", urlTienda.trim());
			}

			return GSON.toJson(Collections.singletonList(mapPedido));
		} catch (Exception e) {
			System.err.println("Error construyendo JSON nativo para FinalizarPedido #" + idPedidoCentral + ": " + e.getMessage());
			return null;
		}
	}

	private static Map<String, Object> construirMapaPayload(int idPedidoCentral, Cliente cliente,
			MotorSolicitud solicitud, MotorResultado resultado, int idFormaPagoTienda, double valorFormaPago,
			String usuario, double tiempoPedido, String origen, String idPedidoAlt, String plataforma, int idPedidoPos,
			String dsnTienda, int pos, String domicilioTercerizado, String empresaTercerizada,
			Map<Integer, String> posTipo) {

		// Construir objeto Cliente en formato JSON para la tienda
		Map<String, Object> mapCliente = new HashMap<String, Object>();
		mapCliente.put("idcliente", cliente != null ? cliente.getIdcliente() : 0);
		mapCliente.put("memcode", cliente != null ? cliente.getMemcode() : 0);
		mapCliente.put("nombres", cliente != null && cliente.getNombres() != null ? cliente.getNombres() : "");
		mapCliente.put("apellidos", cliente != null && cliente.getApellidos() != null ? cliente.getApellidos() : "");
		mapCliente.put("nombrecompania",
				cliente != null && cliente.getNombreCompania() != null ? cliente.getNombreCompania() : "");
		mapCliente.put("direccion", cliente != null && cliente.getDireccion() != null ? cliente.getDireccion() : "");
		String telFijo = cliente != null && cliente.getTelefono() != null ? cliente.getTelefono().trim() : "";
		String telCel = cliente != null && cliente.getTelefonoCelular() != null ? cliente.getTelefonoCelular().trim() : "";
		if (telFijo.isEmpty() && !telCel.isEmpty()) {
			telFijo = telCel;
		}
		if (telCel.isEmpty() && !telFijo.isEmpty()) {
			telCel = telFijo;
		}
		mapCliente.put("telefono", telFijo);
		mapCliente.put("telefonocelular", telCel);
		mapCliente.put("email", cliente != null && cliente.getEmail() != null ? cliente.getEmail() : "");
		mapCliente.put("municipio", cliente != null && cliente.getMunicipio() != null ? cliente.getMunicipio() : "");
		mapCliente.put("idmunicipio", cliente != null ? cliente.getIdMunicipio() : 0);
		mapCliente.put("latitud", cliente != null ? cliente.getLatitud() : 0.0f);
		mapCliente.put("longitud", cliente != null ? cliente.getLontitud() : 0.0f);
		mapCliente.put("distanciatienda", cliente != null ? cliente.getDistanciaTienda() : 0.0);
		mapCliente.put("zonadireccion",
				cliente != null && cliente.getZonaDireccion() != null ? cliente.getZonaDireccion() : "");

		// Trazabilidad transitoria en observaciones: vincular ID Central tradicional y ID Nuevo Motor
		String obsCliente = cliente != null && cliente.getObservacion() != null ? cliente.getObservacion().trim() : "";
		String prefijoTrazabilidad = "[CC #" + idPedidoCentral + (idPedidoPos > 0 ? " | NM #" + idPedidoPos : "") + "] ";
		if (!obsCliente.contains("CC #" + idPedidoCentral)) {
			obsCliente = (prefijoTrazabilidad + obsCliente).trim();
		}
		mapCliente.put("observacion", obsCliente);

		mapCliente.put("idnomenclatura", cliente != null ? cliente.getIdnomenclatura() : 0);
		mapCliente.put("nomenclatura",
				cliente != null && cliente.getNomenclatura() != null ? cliente.getNomenclatura() : "");
		mapCliente.put("numnomenclatura",
				cliente != null && cliente.getNumNomenclatura() != null ? cliente.getNumNomenclatura() : "");
		mapCliente.put("numnomenclatura2",
				cliente != null && cliente.getNumNomenclatura2() != null ? cliente.getNumNomenclatura2() : "");
		mapCliente.put("num3", cliente != null && cliente.getNum3() != null ? cliente.getNum3() : "");
		mapCliente.put("politicadatos",
				cliente != null && cliente.getPoliticaDatos() != null ? cliente.getPoliticaDatos() : "S");
		mapCliente.put("emailfact",
				cliente != null && cliente.getEmailFacturacion() != null ? cliente.getEmailFacturacion() : "");
		mapCliente.put("clientesiniden",
				cliente != null && cliente.getClienteSinIden() != null ? cliente.getClienteSinIden() : "S");
		mapCliente.put("idtipopersona", (cliente != null && cliente.getIdTipoPersona() > 0) ? cliente.getIdTipoPersona() : 2);
		mapCliente.put("identificacion",
				cliente != null && cliente.getIdentificacion() != null ? cliente.getIdentificacion() : "");

		List<Map<String, Object>> arrayCliente = new ArrayList<Map<String, Object>>();
		arrayCliente.add(mapCliente);

		// Construir JSON principal del pedido para la tienda
		Map<String, Object> mapPedido = new HashMap<String, Object>();
		mapPedido.put("idpedido", idPedidoCentral);
		mapPedido.put("valortotal", resultado.total);
		mapPedido.put("descuento", resultado.descuento);

		String motivoDesc = "";
		if (solicitud != null && solicitud.descuentos != null && solicitud.descuentos.motivoDescuento != null
				&& !solicitud.descuentos.motivoDescuento.trim().isEmpty()) {
			motivoDesc = solicitud.descuentos.motivoDescuento.trim();
		} else if (resultado.descuento > 0) {
			motivoDesc = "DESCUENTO MOTOR";
		}
		mapPedido.put("motivodescuento", motivoDesc);

		double reintegroVal = 0.0;
		if (idFormaPagoTienda == 1 && valorFormaPago > resultado.total) {
			reintegroVal = valorFormaPago - resultado.total;
		}
		mapPedido.put("reintegro", reintegroVal > 0 ? String.valueOf((long) reintegroVal) : "");
		mapPedido.put("insertado", "true");
		mapPedido.put("dsntienda", dsnTienda);
		mapPedido.put("pos", pos);
		mapPedido.put("memcode", cliente != null ? cliente.getMemcode() : 0);
		mapPedido.put("indicadoract", cliente == null || cliente.getMemcode() == 0);
		mapPedido.put("valorformapago", (idFormaPagoTienda == 1 && valorFormaPago > 0) ? valorFormaPago : resultado.total);
		mapPedido.put("idformapagotienda", idFormaPagoTienda > 0 ? idFormaPagoTienda : 1);
		// Las tiendas locales hacen INNER JOIN contra tiendaamericana.usuario(nombre):
		// solo existe "CONTACT" para pedidos del Contact Center; el usuario real del asesor queda en pizzaamericana.pedido.
		mapPedido.put("usuariopedido", "CONTACT");
		mapPedido.put("tiempopedido", (int) tiempoPedido);

		String idAltCalculado = (idPedidoAlt != null && !idPedidoAlt.trim().isEmpty())
				? idPedidoAlt.trim()
				: "NM";

		String origenCalculado = (origen != null && !origen.trim().isEmpty()
				&& !"CC-NUEVO".equalsIgnoreCase(origen.trim()))
						? origen.trim()
						: "C";

		mapPedido.put("origen", origenCalculado);
		mapPedido.put("programado",
				solicitud != null && solicitud.contexto != null && solicitud.contexto.programado ? "S" : "N");
		mapPedido.put("horaprogramado",
				solicitud != null && solicitud.contexto != null && solicitud.contexto.horaProgramado != null
						? solicitud.contexto.horaProgramado
						: "");
		mapPedido.put("idtipopedido", solicitud != null && solicitud.contexto != null ? solicitud.contexto.idtipopedido : 1);
		mapPedido.put("plataforma", plataforma != null ? plataforma : "");
		mapPedido.put("idpedidoalt", idAltCalculado);
		mapPedido.put("domiciliotercerizado", domicilioTercerizado != null && !domicilioTercerizado.isEmpty() ? domicilioTercerizado : "N");
		mapPedido.put("empresatercerizada", empresaTercerizada != null ? empresaTercerizada : "");
		mapPedido.put("cliente", GSON.toJson(arrayCliente));

		// Normalizar pizzas al formato nativo POS de dos mitades (D1 0.5 + A/MC/MS M1 + D2 0.5 + A/MC/MS M2)
		List<MotorResultado.Linea> lineasEnvio = normalizarLineasParaPos(resultado.lineas, posTipo);

		// Agregar cada linea indexada 1..N
		Map<Integer, Integer> refToIdProducto = new HashMap<Integer, Integer>();
		for (MotorResultado.Linea l : lineasEnvio) {
			refToIdProducto.put(l.ref, l.idproducto);
		}

		int contador = 1;
		for (MotorResultado.Linea l : lineasEnvio) {
			int idModificadorProd = 0;
			if (l.refModificador > 0 && refToIdProducto.containsKey(l.refModificador)) {
				idModificadorProd = refToIdProducto.get(l.refModificador);
			}
			mapPedido.put("idproductoext" + contador, l.idproducto);
			mapPedido.put("cantidad" + contador, l.cantidad);
			mapPedido.put("esmaster" + contador, l.refMaster == 0);
			mapPedido.put("idmaster" + contador, l.refMaster);
			mapPedido.put("idmodificador" + contador, idModificadorProd);
			mapPedido.put("iddetalle" + contador, l.ref);
			mapPedido.put("valor" + contador, l.valorUnitario);
			contador++;
		}
		int totalItems = contador - 1;
		mapPedido.put("cantidaditempedido", totalItems);

		return mapPedido;
	}

	/**
	 * Formatea el nombre de plataforma con el sufijo de domicilio propio/plataforma
	 * requerido por FinalizarPedidoPixel en tienda.
	 */
	public static String formatearPlataformaMarcacion(String nombreMarcacion, String indicadorDomiPropio) {
		if (nombreMarcacion == null || nombreMarcacion.trim().isEmpty()) {
			return "";
		}
		String nom = nombreMarcacion.trim();
		if ("S".equalsIgnoreCase(indicadorDomiPropio)) {
			return nom + " DOMI-Prop";
		} else if ("N".equalsIgnoreCase(indicadorDomiPropio)) {
			return nom + " DOMI-Plat";
		}
		return nom;
	}

	/**
	 * Carga el mapa idproducto -> tipo_producto desde pos_central.producto.
	 */
	public static Map<Integer, String> cargarTiposProductoPos(Connection con) {
		Map<Integer, String> posTipo = new HashMap<Integer, String>();
		if (con == null) {
			return posTipo;
		}
		String sql = "SELECT idproducto, tipo_producto FROM pos_central.producto";
		try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				String tipo = rs.getString(2);
				posTipo.put(rs.getInt(1), tipo != null ? tipo.trim().toUpperCase() : "");
			}
		} catch (Exception e) {
			System.err.println("Advertencia cargando tipos de producto POS: " + e.getMessage());
		}
		return posTipo;
	}

	/**
	 * Normaliza las lineas del motor al formato que espera el POS y la pantalla de cocina de la tienda:
	 * toda pizza con sabor (tipo 'D') se emite como dos mitades secuenciales [D1, A/MC/MS M1, D2, A/MC/MS M2],
	 * dividiendo en 0.5 + 0.5 los sabores enteros y las adiciones/modificadores aplicados a toda la pizza.
	 * Es idempotente si las lineas ya vienen divididas en dos mitades.
	 */
	public static List<MotorResultado.Linea> normalizarLineasParaPos(List<MotorResultado.Linea> origen,
			Map<Integer, String> posTipo) {
		if (origen == null || origen.isEmpty() || posTipo == null || posTipo.isEmpty()) {
			return origen;
		}

		Map<Integer, List<MotorResultado.Linea>> hijasPorMaster = new HashMap<Integer, List<MotorResultado.Linea>>();
		for (MotorResultado.Linea l : origen) {
			if (l.refMaster > 0) {
				if (!hijasPorMaster.containsKey(l.refMaster)) {
					hijasPorMaster.put(l.refMaster, new ArrayList<MotorResultado.Linea>());
				}
				hijasPorMaster.get(l.refMaster).add(l);
			}
		}

		List<MotorResultado.Linea> salida = new ArrayList<MotorResultado.Linea>();
		int nextRef = 1;

		for (MotorResultado.Linea masterOrig : origen) {
			if (masterOrig.refMaster != 0) {
				continue;
			}
			MotorResultado.Linea masterNueva = clonarLinea(masterOrig, nextRef++, 0, 0, masterOrig.cantidad,
					masterOrig.mitad);
			salida.add(masterNueva);

			List<MotorResultado.Linea> hijas = hijasPorMaster.get(masterOrig.ref);
			if (hijas == null || hijas.isEmpty()) {
				continue;
			}

			List<Integer> dIndices = new ArrayList<Integer>();
			for (int i = 0; i < hijas.size(); i++) {
				if ("D".equals(obtenerTipoPos(posTipo, hijas.get(i).idproducto))) {
					dIndices.add(i);
				}
			}

			if (dIndices.isEmpty() || dIndices.size() > 2) {
				Map<Integer, Integer> refMap = new HashMap<Integer, Integer>();
				refMap.put(masterOrig.ref, masterNueva.ref);
				for (MotorResultado.Linea h : hijas) {
					int refMod = remapearRef(h.refModificador, refMap);
					MotorResultado.Linea hn = clonarLinea(h, nextRef++, masterNueva.ref, refMod, h.cantidad, h.mitad);
					refMap.put(h.ref, hn.ref);
					salida.add(hn);
				}
				continue;
			}

			double qMaster = masterOrig.cantidad > 0 ? masterOrig.cantidad : 1.0;
			MotorResultado.Linea d1Orig;
			MotorResultado.Linea d2Orig;
			int d2IdxEnHijas = -1;
			MotorResultado.Linea d1Nueva;
			MotorResultado.Linea d2Nueva;

			if (dIndices.size() == 1) {
				d1Orig = hijas.get(dIndices.get(0));
				d2Orig = d1Orig;
				d1Nueva = clonarLinea(d1Orig, 0, masterNueva.ref, 0, d1Orig.cantidad / 2.0, 1);
				d2Nueva = clonarLinea(d1Orig, 0, masterNueva.ref, 0, d1Orig.cantidad / 2.0, 2);
			} else {
				int idx0 = dIndices.get(0);
				int idx1 = dIndices.get(1);
				MotorResultado.Linea firstD = hijas.get(idx0);
				MotorResultado.Linea secondD = hijas.get(idx1);
				if (firstD.mitad == 2 && secondD.mitad == 1) {
					d1Orig = secondD;
					d2Orig = firstD;
					d2IdxEnHijas = idx0;
				} else {
					d1Orig = firstD;
					d2Orig = secondD;
					d2IdxEnHijas = idx1;
				}
				d1Nueva = clonarLinea(d1Orig, 0, masterNueva.ref, 0, d1Orig.cantidad, 1);
				d2Nueva = clonarLinea(d2Orig, 0, masterNueva.ref, 0, d2Orig.cantidad, 2);
			}

			List<MotorResultado.Linea> m1Items = new ArrayList<MotorResultado.Linea>();
			List<MotorResultado.Linea> m2Items = new ArrayList<MotorResultado.Linea>();
			List<MotorResultado.Linea> otrosItems = new ArrayList<MotorResultado.Linea>();

			for (int i = 0; i < hijas.size(); i++) {
				if (dIndices.contains(i)) {
					continue;
				}
				MotorResultado.Linea h = hijas.get(i);
				String tip = obtenerTipoPos(posTipo, h.idproducto);
				boolean esAdicion = "A".equals(tip);
				boolean esMod = "MC".equals(tip) || "MS".equals(tip) || "MODIFICADOR".equals(h.origen);

				if (!esAdicion && !esMod) {
					otrosItems.add(h);
					continue;
				}

				int destino; // 0 = ambas mitades, 1 = mitad 1, 2 = mitad 2
				if (h.mitad == 1) {
					destino = 1;
				} else if (h.mitad == 2) {
					destino = 2;
				} else if (dIndices.size() == 1) {
					destino = (h.cantidad >= qMaster - 1e-6) ? 0 : 1;
				} else {
					if (esMod && h.refModificador == d2Orig.ref && h.refModificador != d1Orig.ref
							&& h.cantidad <= d2Orig.cantidad + 1e-6) {
						destino = 2;
					} else if (esMod && h.refModificador == d1Orig.ref && h.refModificador != d2Orig.ref
							&& h.cantidad <= d1Orig.cantidad + 1e-6) {
						destino = 1;
					} else if (h.cantidad >= qMaster - 1e-6) {
						destino = 0;
					} else {
						destino = (d2IdxEnHijas >= 0 && i > d2IdxEnHijas) ? 2 : 1;
					}
				}

				if (destino == 0) {
					double mitadCant = h.cantidad / 2.0;
					m1Items.add(clonarLinea(h, 0, masterNueva.ref, h.refModificador, mitadCant, 1));
					m2Items.add(clonarLinea(h, 0, masterNueva.ref, h.refModificador, mitadCant, 2));
				} else if (destino == 1) {
					m1Items.add(clonarLinea(h, 0, masterNueva.ref, h.refModificador, h.cantidad, 1));
				} else {
					m2Items.add(clonarLinea(h, 0, masterNueva.ref, h.refModificador, h.cantidad, 2));
				}
			}

			d1Nueva.ref = nextRef++;
			salida.add(d1Nueva);
			for (MotorResultado.Linea item : m1Items) {
				item.ref = nextRef++;
				if (item.refModificador > 0) {
					item.refModificador = d1Nueva.ref;
				}
				salida.add(item);
			}

			d2Nueva.ref = nextRef++;
			salida.add(d2Nueva);
			for (MotorResultado.Linea item : m2Items) {
				item.ref = nextRef++;
				if (item.refModificador > 0) {
					item.refModificador = d2Nueva.ref;
				}
				salida.add(item);
			}

			Map<Integer, Integer> refMapOtros = new HashMap<Integer, Integer>();
			refMapOtros.put(masterOrig.ref, masterNueva.ref);
			refMapOtros.put(d1Orig.ref, d1Nueva.ref);
			refMapOtros.put(d2Orig.ref, d2Nueva.ref);
			for (MotorResultado.Linea otro : otrosItems) {
				int refMod = remapearRef(otro.refModificador, refMapOtros);
				MotorResultado.Linea on = clonarLinea(otro, nextRef++, masterNueva.ref, refMod, otro.cantidad,
						otro.mitad);
				refMapOtros.put(otro.ref, on.ref);
				salida.add(on);
			}
		}

		return salida;
	}

	private static String obtenerTipoPos(Map<Integer, String> posTipo, int idProducto) {
		if (posTipo == null) {
			return "";
		}
		String tip = posTipo.get(idProducto);
		return tip != null ? tip.trim().toUpperCase() : "";
	}

	private static int remapearRef(int refOrig, Map<Integer, Integer> refMap) {
		if (refOrig <= 0) {
			return 0;
		}
		return refMap.containsKey(refOrig) ? refMap.get(refOrig) : 0;
	}

	private static MotorResultado.Linea clonarLinea(MotorResultado.Linea src, int newRef, int newMaster, int newMod,
			double newCantidad, int newMitad) {
		MotorResultado.Linea c = new MotorResultado.Linea();
		c.ref = newRef;
		c.idproducto = src.idproducto;
		c.descripcion = src.descripcion;
		c.cantidad = newCantidad;
		c.valorUnitario = src.valorUnitario;
		c.valorTotal = newCantidad * src.valorUnitario;
		c.refMaster = newMaster;
		c.refModificador = newMod;
		c.origen = src.origen;
		c.mitad = newMitad;
		c.esAdicion = src.esAdicion;
		return c;
	}
}
