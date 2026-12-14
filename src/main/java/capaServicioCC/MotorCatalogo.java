package capaServicioCC;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.google.gson.Gson;

import capaControladorCC.motor.CatalogoPos;
import conexionCC.ConexionBaseDatos;

/**
 * Endpoint API REST para consulta del Catalogo Unificado del POS (pos_central)
 * para frontends (Contact Center, Tienda Virtual, Agente de Voz).
 *
 * Rutas: /api/motor/catalogo y /MotorCatalogo
 * Metodos: GET, OPTIONS
 * Parametros:
 *   - accion=menu: Lista de categorias (multimenus) y productos configurados en cada cuadrícula.
 *   - accion=producto&id=...: Ficha del producto con preguntas forzadas, opciones y precios.
 *   - accion=tiendas: Lista de puntos de venta activos con su tipo de POS.
 */
@WebServlet({ "/api/motor/catalogo", "/MotorCatalogo" })
public class MotorCatalogo extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Gson GSON = new Gson();

	@Override
	protected void doOptions(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		configurarCors(response);
		response.setStatus(HttpServletResponse.SC_OK);
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		configurarCors(response);
		response.setContentType("application/json;charset=UTF-8");
		PrintWriter out = response.getWriter();

		String accion = request.getParameter("accion");
		if (accion == null || accion.trim().isEmpty()) {
			accion = "menu";
		}

		try (Connection con = new ConexionBaseDatos().obtenerConexionBDPrincipal()) {
			String canal = request.getParameter("canal");
			if (canal == null || canal.trim().isEmpty()) {
				canal = "CONTACT";
			} else {
				canal = canal.trim().toUpperCase();
			}
			int idTienda = parsearIdTienda(request.getParameter("idtienda"));
			if ("menu".equalsIgnoreCase(accion)) {
				// El menu dejo de ser uno solo: cada canal tiene el suyo en
				// pos_central.configuracion_menu. Esta pantalla la usa el Contact
				// Center, asi que ese es el canal por defecto; el parametro queda
				// para poder pedir el de las tiendas sin tocar codigo.
				out.write(obtenerMenuCompleto(con, canal, idTienda));
			} else if ("producto".equalsIgnoreCase(accion)) {
				String idStr = request.getParameter("id");
				int idProducto = (idStr != null && !idStr.trim().isEmpty()) ? Integer.parseInt(idStr.trim()) : 0;
				out.write(obtenerDetalleProducto(con, idProducto, canal, idTienda));
			} else if ("modificadores".equalsIgnoreCase(accion)) {
				String idStr = request.getParameter("id");
				int idProducto = (idStr != null && !idStr.trim().isEmpty()) ? Integer.parseInt(idStr.trim()) : 0;
				out.write(obtenerModificadoresProducto(con, idProducto));
			} else if ("tiendas".equalsIgnoreCase(accion)) {
				out.write(obtenerTiendas(con));
			} else {
				response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
				out.write("{\"error\":\"Accion no soportada: " + accion + "\"}");
			}
		} catch (Throwable t) {
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.write("{\"error\":\"Error consultando catalogo: " + t.getMessage() + "\"}");
		}
	}

	private int parsearIdTienda(String raw) {
		if (raw == null || raw.trim().isEmpty()) {
			return 0;
		}
		try {
			int id = Integer.parseInt(raw.trim());
			return id > 0 ? id : 0;
		} catch (Exception e) {
			return 0;
		}
	}

	/**
	 * Resuelve los idproducto de pos_central que corresponden a productos bloqueados
	 * para la tienda en pizzaamericana.producto_no_existente (conectando el bloqueador
	 * del tomador anterior con el catalogo de pos_central).
	 */
	private java.util.Set<Integer> obtenerProductosBloqueadosPos(Connection con, int idTienda) {
		java.util.Set<Integer> bloqueados = new java.util.HashSet<Integer>();
		if (con == null || idTienda <= 0) {
			return bloqueados;
		}
		// 1. Mapeo directo por equivalencia_producto (evitando colisiones con especialidades 'ESPECIALIDAD')
		String sqlEq = "SELECT DISTINCT ep.idproducto_pos "
				+ "FROM pizzaamericana.producto_no_existente pne "
				+ "JOIN pos_central.equivalencia_producto ep "
				+ "  ON ep.idproducto_central = pne.idproducto "
				+ " AND COALESCE(ep.idespecialidad_central, 0) = 0 "
				+ " AND ep.tipo IN ('PRODUCTO', 'EXCEPCION') "
				+ "WHERE pne.idtienda = ? AND pne.idproducto > 0 AND ep.idproducto_pos > 0";
		try (PreparedStatement ps = con.prepareStatement(sqlEq)) {
			ps.setInt(1, idTienda);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					bloqueados.add(rs.getInt(1));
				}
			}
		} catch (Exception ignored) {
		}
		// 2. Respaldo por nombre normalizado (cubre bebidas mapeadas solo como SABOR o sin equivalencia directa)
		String sqlNom = "SELECT DISTINCT pp.idproducto "
				+ "FROM pizzaamericana.producto_no_existente pne "
				+ "JOIN pizzaamericana.producto lp ON lp.idproducto = pne.idproducto "
				+ "JOIN pos_central.producto pp "
				+ "  ON LOWER(TRIM(pp.descripcion)) = LOWER(TRIM(REPLACE(REPLACE(lp.nombre, '(ESP)', ''), '  ', ' '))) "
				+ "WHERE pne.idtienda = ? AND pne.idproducto > 0 "
				+ "  AND (pp.no_venta = 0 OR pp.no_venta = '0' OR pp.no_venta = 0x30) "
				+ "  AND COALESCE(pp.tipo_producto, '') <> 'D'";
		try (PreparedStatement ps = con.prepareStatement(sqlNom)) {
			ps.setInt(1, idTienda);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					bloqueados.add(rs.getInt(1));
				}
			}
		} catch (Exception ignored) {
		}
		return bloqueados;
	}

	private String obtenerMenuCompleto(Connection con, String canal, int idTienda) throws Exception {
		java.util.Set<Integer> bloqueadosPos = obtenerProductosBloqueadosPos(con, idTienda);
		// 1. Obtener categorias (multimenus)
		String sqlMulti = "select idmultimenu, nombre from pos_central.nombre_multimenu order by idmultimenu";
		List<Map<String, Object>> listaMulti = new ArrayList<Map<String, Object>>();
		Map<Integer, Map<String, Object>> mapaMulti = new HashMap<Integer, Map<String, Object>>();

		try (PreparedStatement ps = con.prepareStatement(sqlMulti); ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				Map<String, Object> m = new HashMap<String, Object>();
				int id = rs.getInt("idmultimenu");
				m.put("idmultimenu", id);
				m.put("nombre", rs.getString("nombre"));
				m.put("items", new ArrayList<Map<String, Object>>());
				listaMulti.add(m);
				mapaMulti.put(id, m);
			}
		}

		// 2. Obtener productos configurados en la cuadricula de cada multimenu
		String sqlItems = "select cm.multimenu, cm.menu, cm.fila, cm.columna, cm.idproducto, "
				+ "p.descripcion, p.tipo_producto as tipo, p.precio1, p.precio2, p.precio_pila, p.promocion, p.empleado, p.precio_puntos "
				+ "from pos_central.configuracion_menu cm "
				+ "join pos_central.producto p on p.idproducto = cm.idproducto "
				// El parentesis alrededor del no_venta no es adorno: sin el, el OR
				// se comia el filtro de canal y el menu salia con los dos canales
				// mezclados.
				+ "where cm.canal = ? "
				+ "  and (p.no_venta = 0 or p.no_venta = '0' or p.no_venta = 0x30) "
				+ "order by cm.multimenu, cm.fila, cm.columna";

		Map<Integer, CatalogoPos.Horario> horarios = CatalogoPos.cargarHorariosEfectivos(con, canal);
		Calendar calCol = CatalogoPos.calendarioAhoraColombia();
		int diaCol = calCol.get(Calendar.DAY_OF_WEEK);
		SimpleDateFormat sdfHHmm = new SimpleDateFormat("HH:mm");
		sdfHHmm.setTimeZone(CatalogoPos.ZONA_COLOMBIA);
		String horaCol = sdfHHmm.format(calCol.getTime());
		java.util.Set<Integer> gaseosasPresentes = new java.util.HashSet<Integer>();

		try (PreparedStatement ps = con.prepareStatement(sqlItems)) {
			ps.setString(1, canal);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					int idMulti = rs.getInt("multimenu");
					Map<String, Object> multi = mapaMulti.get(idMulti);
					if (multi != null) {
						@SuppressWarnings("unchecked")
						List<Map<String, Object>> items = (List<Map<String, Object>>) multi.get("items");
						Map<String, Object> item = new HashMap<String, Object>();
						int idProd = rs.getInt("idproducto");
						if (bloqueadosPos.contains(idProd)) {
							continue;
						}
						if (idMulti == 2) {
							gaseosasPresentes.add(idProd);
						}
						item.put("idproducto", idProd);
						item.put("descripcion", rs.getString("descripcion"));
						item.put("tipo", rs.getString("tipo"));
						item.put("precio", rs.getDouble("precio1"));
						item.put("precio2", rs.getDouble("precio2"));
						item.put("precioPila", rs.getInt("precio_pila"));
						item.put("promocion", rs.getString("promocion"));
						item.put("empleado", rs.getString("empleado"));
						item.put("precioPuntos", rs.getDouble("precio_puntos"));
						item.put("menu", rs.getInt("menu"));
						item.put("fila", rs.getInt("fila"));
						item.put("columna", rs.getInt("columna"));
						CatalogoPos.Horario h = horarios.get(idProd);
						if (h != null) {
							item.put("horario", h.toMap(diaCol, horaCol));
						}
						items.add(item);
					}
				}
			}
		}

		// Asegurar que en CONTACT la pestaña de Gaseosas (multimenu = 2) incluya tambien las bebidas
		// activas del menu de TIENDA (ej. gaseosas de $8.000) que pudieran faltar en configuracion_menu CONTACT.
		if ("CONTACT".equalsIgnoreCase(canal) && mapaMulti.containsKey(2)) {
			String sqlGasTienda = "select cm.multimenu, cm.menu, cm.fila, cm.columna, cm.idproducto, "
					+ "p.descripcion, p.tipo_producto as tipo, p.precio1, p.precio2, p.precio_pila, p.promocion, p.empleado, p.precio_puntos "
					+ "from pos_central.configuracion_menu cm "
					+ "join pos_central.producto p on p.idproducto = cm.idproducto "
					+ "where cm.canal = 'TIENDA' and cm.multimenu = 2 "
					+ "  and (p.no_venta = 0 or p.no_venta = '0' or p.no_venta = 0x30) "
					+ "  and cm.idproducto not in (506, 530, 531, 532, 533, 615) "
					+ "order by cm.fila, cm.columna";
			Map<String, Object> multiGas = mapaMulti.get(2);
			@SuppressWarnings("unchecked")
			List<Map<String, Object>> itemsGas = (List<Map<String, Object>>) multiGas.get("items");
			try (PreparedStatement ps = con.prepareStatement(sqlGasTienda); ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					int idProd = rs.getInt("idproducto");
					if (bloqueadosPos.contains(idProd) || gaseosasPresentes.contains(idProd)) {
						continue;
					}
					gaseosasPresentes.add(idProd);
					Map<String, Object> item = new HashMap<String, Object>();
					item.put("idproducto", idProd);
					item.put("descripcion", rs.getString("descripcion"));
					item.put("tipo", rs.getString("tipo"));
					item.put("precio", rs.getDouble("precio1"));
					item.put("precio2", rs.getDouble("precio2"));
					item.put("precioPila", rs.getInt("precio_pila"));
					item.put("promocion", rs.getString("promocion"));
					item.put("empleado", rs.getString("empleado"));
					item.put("precioPuntos", rs.getDouble("precio_puntos"));
					item.put("menu", rs.getInt("menu"));
					item.put("fila", rs.getInt("fila"));
					item.put("columna", rs.getInt("columna"));
					CatalogoPos.Horario h = horarios.get(idProd);
					if (h != null) {
						item.put("horario", h.toMap(diaCol, horaCol));
					}
					itemsGas.add(item);
				}
			}
		}

		Map<String, Object> resp = new HashMap<String, Object>();
		resp.put("servidorFechaHora", CatalogoPos.fechaHoraAhoraColombia());
		resp.put("idtienda", idTienda);
		resp.put("bloqueadosPos", bloqueadosPos);
		resp.put("multimenus", listaMulti);
		return GSON.toJson(resp);
	}

	private String obtenerDetalleProducto(Connection con, int idProducto, String canal, int idTienda) throws Exception {
		if (idProducto <= 0) {
			return "{\"error\":\"idproducto invalido\"}";
		}

		java.util.Set<Integer> bloqueadosPos = obtenerProductosBloqueadosPos(con, idTienda);
		Map<String, Object> resp = new HashMap<String, Object>();
		resp.put("idtienda", idTienda);
		resp.put("bloqueadoTienda", Boolean.valueOf(bloqueadosPos.contains(idProducto)));

		// Cuantas preguntas forzadas tiene el producto en pos_central: 5, o 10 con la migracion 2026_11_12_01
		final int nPreg = capaControladorCC.motor.CatalogoPos.cantidadPreguntas(con);
		final StringBuilder cp = new StringBuilder();
		for (int i = 1; i <= nPreg; i++) {
			cp.append(i > 1 ? ", " : "").append("idpreguntaforzada").append(i);
		}
		// Datos basicos del producto
		String sqlP = "select idproducto, descripcion, tipo_producto as tipo, precio1, precio2, precio_pila, id_producto_depende, precio_puntos, promocion, empleado, modificadorcon, modificadorsin, mod_con_pregunta, "
				+ cp + " "
				+ "from pos_central.producto where idproducto = ?";
		int[] idPreguntas = new int[nPreg];

		try (PreparedStatement ps = con.prepareStatement(sqlP)) {
			ps.setInt(1, idProducto);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return "{\"error\":\"Producto no encontrado\"}";
				}
				resp.put("idproducto", rs.getInt("idproducto"));
				resp.put("descripcion", rs.getString("descripcion"));
				resp.put("tipo", rs.getString("tipo"));
				resp.put("precio1", rs.getDouble("precio1"));
				resp.put("precio2", rs.getDouble("precio2"));
				resp.put("precioPila", rs.getInt("precio_pila"));
				resp.put("idProductoDepende", rs.getInt("id_producto_depende"));
				resp.put("precioPuntos", rs.getDouble("precio_puntos"));
				resp.put("promocion", rs.getString("promocion"));
				resp.put("empleado", rs.getString("empleado"));
				resp.put("modificadorcon", rs.getInt("modificadorcon"));
				resp.put("modificadorsin", rs.getInt("modificadorsin"));
				resp.put("modConPregunta", rs.getInt("mod_con_pregunta"));

				for (int i = 0; i < nPreg; i++) {
					idPreguntas[i] = rs.getInt("idpreguntaforzada" + (i + 1));
				}
			}
		}

		// Productos incluidos por defecto (ej. salsas $0)
		String sqlInc = "select pi.idproductoincluye, p.descripcion, pi.precio as columna_precio "
				+ "from pos_central.producto_incluido pi "
				+ "join pos_central.producto p on p.idproducto = pi.idproductoincluye "
				+ "where pi.idproductoincluido = ?";
		List<Map<String, Object>> incluidos = new ArrayList<Map<String, Object>>();
		try (PreparedStatement ps = con.prepareStatement(sqlInc)) {
			ps.setInt(1, idProducto);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> inc = new HashMap<String, Object>();
					inc.put("idproducto", rs.getInt("idproductoincluye"));
					inc.put("descripcion", rs.getString("descripcion"));
					inc.put("columnaPrecio", rs.getString("columna_precio"));
					incluidos.add(inc);
				}
			}
		}
		resp.put("incluidos", incluidos);

		// Preguntas forzadas con sus opciones
		List<Map<String, Object>> preguntas = new ArrayList<Map<String, Object>>();
		for (int idPregunta : idPreguntas) {
			if (idPregunta <= 0) {
				continue;
			}
			String sqlPreg = "select idpregunta, titulopregunta, descripcion, obliga_eleccion, "
					+ "numero_minimo_eleccion, numero_maximo_eleccion, permite_dividir "
					+ "from pos_central.pregunta where idpregunta = ?";
			Map<String, Object> preg = new HashMap<String, Object>();
			try (PreparedStatement ps = con.prepareStatement(sqlPreg)) {
				ps.setInt(1, idPregunta);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						preg.put("idpregunta", rs.getInt("idpregunta"));
						preg.put("titulo", rs.getString("titulopregunta"));
						preg.put("descripcion", rs.getString("descripcion"));
						preg.put("obligaEleccion", rs.getInt("obliga_eleccion"));
						preg.put("minimo", rs.getInt("numero_minimo_eleccion"));
						preg.put("maximo", rs.getInt("numero_maximo_eleccion"));
						preg.put("permiteDividir", rs.getInt("permite_dividir"));
					}
				}
			}

			// Opciones de esta pregunta (ordenadas alfabeticamente por descripcion), excluyendo bloqueadas en tienda
			String sqlOp = "select ef.idproducto, p.descripcion, p.tipo_producto as tipo, ef.precio as col_precio, "
					+ "p.precio1, p.precio2, p.precio3, p.precio4, p.precio5, p.precio6, p.precio7, p.precio8, p.precio9, p.precio10, "
					+ "p.modificadorcon, p.modificadorsin, p.mod_con_pregunta "
					+ "from pos_central.eleccion_forzada ef "
					+ "join pos_central.producto p on p.idproducto = ef.idproducto "
					+ "where ef.idpregunta = ? and ef.estado = 1 and (p.no_venta = 0 or p.no_venta = '0' or p.no_venta = 0x30) "
					+ "order by p.descripcion";
			List<Map<String, Object>> opciones = new ArrayList<Map<String, Object>>();
			try (PreparedStatement ps = con.prepareStatement(sqlOp)) {
				ps.setInt(1, idPregunta);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						int idOpcion = rs.getInt("idproducto");
						if (bloqueadosPos.contains(idOpcion)) {
							continue;
						}
						Map<String, Object> op = new HashMap<String, Object>();
						op.put("idproducto", idOpcion);
						op.put("descripcion", rs.getString("descripcion"));
						op.put("tipo", rs.getString("tipo"));
						String colPrecio = rs.getString("col_precio");
						if (colPrecio == null || colPrecio.trim().isEmpty()) {
							colPrecio = "precio1";
						} else {
							colPrecio = colPrecio.trim().toLowerCase();
						}
						double valorPrecio = 0.0;
						try {
							valorPrecio = rs.getDouble(colPrecio);
						} catch (Exception ex) {
							valorPrecio = rs.getDouble("precio1");
						}
						op.put("precio", valorPrecio);
						int mCon = rs.getInt("modificadorcon");
						int mSin = rs.getInt("modificadorsin");
						int mPre = rs.getInt("mod_con_pregunta");
						op.put("modificadorcon", mCon);
						op.put("modificadorsin", mSin);
						op.put("modConPregunta", mPre);
						if (mCon > 0 || mPre == 1) {
							op.put("tieneModificadores", true);
						}
						opciones.add(op);
					}
				}
			}
			preg.put("opciones", opciones);
			preguntas.add(preg);
		}
		resp.put("preguntas", preguntas);

		CatalogoPos.Horario hProd = CatalogoPos.obtenerHorarioEfectivo(con, canal, idProducto);
		Calendar calCol = CatalogoPos.calendarioAhoraColombia();
		int diaCol = calCol.get(Calendar.DAY_OF_WEEK);
		SimpleDateFormat sdfHHmm = new SimpleDateFormat("HH:mm");
		sdfHHmm.setTimeZone(CatalogoPos.ZONA_COLOMBIA);
		String horaCol = sdfHHmm.format(calCol.getTime());
		resp.put("servidorFechaHora", CatalogoPos.fechaHoraAhoraColombia());
		if (hProd != null) {
			Map<String, Object> mapHorario = hProd.toMap(diaCol, horaCol);
			resp.put("enHorario", mapHorario.get("enHorario"));
			resp.put("horario", mapHorario);
		} else {
			resp.put("enHorario", Boolean.TRUE);
		}

		return GSON.toJson(resp);
	}

	private String obtenerModificadoresProducto(Connection con, int idProducto) throws Exception {
		if (idProducto <= 0) {
			return "{\"error\":\"idproducto invalido\"}";
		}
		Map<String, Object> resp = new HashMap<String, Object>();
		resp.put("idproducto", idProducto);

		String sqlP = "select descripcion, modificadorcon, modificadorsin, mod_con_pregunta "
				+ "from pos_central.producto where idproducto = ?";
		try (PreparedStatement ps = con.prepareStatement(sqlP)) {
			ps.setInt(1, idProducto);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					resp.put("descripcion", rs.getString("descripcion"));
					resp.put("modificadorcon", rs.getInt("modificadorcon"));
					resp.put("modificadorsin", rs.getInt("modificadorsin"));
					resp.put("modConPregunta", rs.getInt("mod_con_pregunta"));
				}
			}
		}

		// Modificadores CON (ingredientes adicionales o para armar)
		String sqlCon = "select c.idproductocon as idproducto, p.descripcion, p.precio1 "
				+ "from pos_central.producto_modificador_con c "
				+ "join pos_central.producto p on c.idproductocon = p.idproducto "
				+ "where c.idproducto = ? "
				+ "order by p.descripcion";
		List<Map<String, Object>> listaCon = new ArrayList<Map<String, Object>>();
		try (PreparedStatement ps = con.prepareStatement(sqlCon)) {
			ps.setInt(1, idProducto);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> m = new HashMap<String, Object>();
					m.put("idproducto", rs.getInt("idproducto"));
					m.put("descripcion", rs.getString("descripcion"));
					m.put("precio", rs.getDouble("precio1"));
					listaCon.add(m);
				}
			}
		}
		resp.put("modificadoresCon", listaCon);

		// Modificadores SIN (ingredientes que se pueden retirar)
		String sqlSin = "select s.idproductosin as idproducto, p.descripcion, p.precio1 "
				+ "from pos_central.producto_modificador_sin s "
				+ "join pos_central.producto p on s.idproductosin = p.idproducto "
				+ "where s.idproducto = ? "
				+ "order by p.descripcion";
		List<Map<String, Object>> listaSin = new ArrayList<Map<String, Object>>();
		try (PreparedStatement ps = con.prepareStatement(sqlSin)) {
			ps.setInt(1, idProducto);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> m = new HashMap<String, Object>();
					m.put("idproducto", rs.getInt("idproducto"));
					m.put("descripcion", rs.getString("descripcion"));
					m.put("precio", rs.getDouble("precio1"));
					listaSin.add(m);
				}
			}
		}
		resp.put("modificadoresSin", listaSin);

		return GSON.toJson(resp);
	}

	private String obtenerTiendas(Connection con) throws Exception {
		String sql = "select idtienda, nombre, url, dsn, pos, hosbd from pizzaamericana.tienda where funcional = 'S' order by idtienda";
		List<Map<String, Object>> tiendas = new ArrayList<Map<String, Object>>();
		try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				Map<String, Object> t = new HashMap<String, Object>();
				t.put("idtienda", rs.getInt("idtienda"));
				t.put("nombre", rs.getString("nombre"));
				t.put("url", rs.getString("url"));
				t.put("dsn", rs.getString("dsn"));
				t.put("pos", rs.getInt("pos"));
				t.put("host", rs.getString("hosbd"));
				tiendas.add(t);
			}
		}
		Map<String, Object> resp = new HashMap<String, Object>();
		resp.put("tiendas", tiendas);
		return GSON.toJson(resp);
	}

	private void configurarCors(HttpServletResponse response) {
		response.setHeader("Access-Control-Allow-Origin", "*");
		response.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
		response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
	}
}
